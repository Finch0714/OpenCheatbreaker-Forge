package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.ScaledResolutionEvent1;
import com.cheatbreaker.client.mod.ForgePerspectiveMod;
import com.cheatbreaker.client.mod.impl.BlockOverlayMod;
import com.cheatbreaker.client.mod.impl.CooldownsMod;
import com.cheatbreaker.client.mod.impl.HitColorMod;
import com.cheatbreaker.client.mod.impl.HitboxesMod;
import com.cheatbreaker.client.mod.impl.HurtCamMod;
import com.cheatbreaker.client.mod.impl.ParticlesMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

/** Forge event bridge for combat, perspective, particles, hitboxes, and cooldown mods. */
public final class ForgeCombatEvents {
   private final Minecraft mc = Minecraft.getMinecraft();
   private final ForgePerspectiveMod perspective;
   private final HitColorMod hitColor;
   private final HurtCamMod hurtCam;
   private final ParticlesMod particles;
   private final HitboxesMod hitboxes;
   private final CooldownsMod cooldowns;

   private WorldClient lastWorld;

   public ForgeCombatEvents(
      ForgePerspectiveMod perspective,
      HitColorMod hitColor,
      HurtCamMod hurtCam,
      ParticlesMod particles,
      HitboxesMod hitboxes,
      CooldownsMod cooldowns
   ) {
      this.perspective = perspective;
      this.hitColor = hitColor;
      this.hurtCam = hurtCam;
      this.particles = particles;
      this.hitboxes = hitboxes;
      this.cooldowns = cooldowns;
      CombatHooks.registerMods(perspective, hitColor, hurtCam, particles, hitboxes, cooldowns);
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      if (this.perspective != null) {
         this.perspective.onClientTick();
      }
      if (this.lastWorld != this.mc.theWorld) {
         this.lastWorld = this.mc.theWorld;
         CooldownsMod.cooldownEntryList.clear();
      }
   }

   @SubscribeEvent
   public void onWorldUnload(WorldEvent.Unload event) {
      if (event.world == this.mc.theWorld || this.mc.theWorld == null) {
         CooldownsMod.cooldownEntryList.clear();
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onAttackEntity(AttackEntityEvent event) {
      if (this.particles == null || !this.particles.isEnabled() || event.entityPlayer != this.mc.thePlayer || event.target == null) {
         return;
      }
      if (!"Override".equals(this.particles.showWhenAttacking.getStringValue())) {
         return;
      }
      EntityPlayer player = event.entityPlayer;
      Entity target = event.target;
      if (!target.canAttackWithItem()) {
         return;
      }

      if ("Always".equals(this.particles.critParticles.getStringValue())) {
         boolean vanillaCrit = player.fallDistance > 0.0F
            && !player.onGround
            && !player.isOnLadder()
            && !player.isInWater()
            && !player.isPotionActive(Potion.blindness)
            && player.ridingEntity == null
            && target instanceof EntityLivingBase;
         if (!vanillaCrit) {
            this.mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT);
         }
      }

      if ("Always".equals(this.particles.sharpnessParticles.getStringValue())) {
         float enchantModifier = target instanceof EntityLivingBase
            ? EnchantmentHelper.func_152377_a(player.getHeldItem(), ((EntityLivingBase)target).getCreatureAttribute())
            : EnchantmentHelper.func_152377_a(player.getHeldItem(), EnumCreatureAttribute.UNDEFINED);
         if (enchantModifier <= 0.0F) {
            this.mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT_MAGIC);
         }
      }
   }

   @SubscribeEvent
   public void onRenderHudPost(RenderGameOverlayEvent.Post event) {
      if (event.type != ElementType.EXPERIENCE || this.cooldowns == null || !this.cooldowns.isEnabled()) {
         return;
      }
      if (this.mc.thePlayer != null && this.mc.theWorld != null) {
         CheatBreaker.getInstance().getEventBus().handleEvent(new ScaledResolutionEvent1(event.resolution));
      }
   }

   @SubscribeEvent
   public void onRenderWorldLast(RenderWorldLastEvent event) {
      if (this.hitboxes == null || !this.hitboxes.isEnabled()) {
         return;
      }
      if (this.mc.theWorld == null || this.mc.getRenderManager() == null || !this.mc.getRenderManager().isDebugBoundingBox()) {
         return;
      }
      Entity camera = this.mc.getRenderViewEntity();
      if (camera == null) {
         return;
      }
      float partialTicks = event.partialTicks;
      double viewX = interpolate(camera.lastTickPosX, camera.posX, partialTicks);
      double viewY = interpolate(camera.lastTickPosY, camera.posY, partialTicks);
      double viewZ = interpolate(camera.lastTickPosZ, camera.posZ, partialTicks);

      for (Entity entity : this.mc.theWorld.loadedEntityList) {
         if (entity == null || entity.isDead || entity.isInvisible()) {
            continue;
         }
         double x = interpolate(entity.lastTickPosX, entity.posX, partialTicks) - viewX;
         double y = interpolate(entity.lastTickPosY, entity.posY, partialTicks) - viewY;
         double z = interpolate(entity.lastTickPosZ, entity.posZ, partialTicks) - viewZ;
         this.renderCustomHitbox(entity, x, y, z, partialTicks);
      }
   }

   private void renderCustomHitbox(Entity entity, double x, double y, double z, float partialTicks) {
      boolean isSelf = entity == this.mc.thePlayer;
      HitboxesMod.HitboxSettings settings = this.hitboxes.findHitboxSettings(entity);
      if (settings == null || !settings.show.getBooleanValue()) {
         return;
      }
      if (isSelf && (this.hitboxes.player.showOwnHitbox == null || !this.hitboxes.player.showOwnHitbox.getBooleanValue())) {
         return;
      }

      AxisAlignedBB entityBox = entity.getEntityBoundingBox();
      if (entityBox == null) {
         return;
      }
      AxisAlignedBB box = new AxisAlignedBB(
         entityBox.minX - entity.posX + x,
         entityBox.minY - entity.posY + y,
         entityBox.minZ - entity.posZ + z,
         entityBox.maxX - entity.posX + x,
         entityBox.maxY - entity.posY + y,
         entityBox.maxZ - entity.posZ + z
      );

      int outlineColor = (isSelf && settings.ownHitboxOutlineColor != null ? settings.ownHitboxOutlineColor : settings.outlineColor).getColorValue();
      int overlayColor = (isSelf && settings.ownHitboxOverlayColor != null ? settings.ownHitboxOverlayColor : settings.overlayColor).getColorValue();
      int eyeColor = settings.eyeHeightColor.getColorValue();
      int lookColor = settings.lookVectorColor.getColorValue();

      GlStateManager.depthMask(false);
      GlStateManager.disableTexture2D();
      GlStateManager.disableLighting();
      GlStateManager.disableCull();
      GlStateManager.enableBlend();
      GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
      GL11.glPushAttrib(GL11.GL_LINE_BIT);
      try {
         if (settings.show3.getBooleanValue()) {
            GlStateManager.color(
               (overlayColor >> 16 & 255) / 255.0F,
               (overlayColor >> 8 & 255) / 255.0F,
               (overlayColor & 255) / 255.0F,
               (overlayColor >>> 24) / 255.0F
            );
            BlockOverlayMod.render(box);
         }

         if (settings.show2.getBooleanValue()) {
            GL11.glLineWidth(Math.max(1.0F, settings.lineThickness.getFloatValue()));
            if (settings.show6.getBooleanValue()) {
               GL11.glLineStipple(Math.max(1, settings.lineDistance.getIntValue()), (short)0xAAAA);
               GL11.glEnable(GL11.GL_LINE_STIPPLE);
            }
            RenderGlobal.drawOutlinedBoundingBox(
               box,
               outlineColor >> 16 & 255,
               outlineColor >> 8 & 255,
               outlineColor & 255,
               outlineColor >>> 24
            );
            if (settings.show6.getBooleanValue()) {
               GL11.glDisable(GL11.GL_LINE_STIPPLE);
            }
         }

         if (entity instanceof EntityLivingBase && settings.show4.getBooleanValue()) {
            float halfWidth = entity.width / 2.0F;
            float eyeHeight = entity.getEyeHeight();
            GL11.glLineWidth(1.0F);
            RenderGlobal.drawOutlinedBoundingBox(
               new AxisAlignedBB(
                  x - halfWidth, y + eyeHeight - 0.01F, z - halfWidth,
                  x + halfWidth, y + eyeHeight + 0.01F, z + halfWidth
               ),
               eyeColor >> 16 & 255,
               eyeColor >> 8 & 255,
               eyeColor & 255,
               eyeColor >>> 24
            );
         }

         if (settings.show5.getBooleanValue()) {
            Vec3 look = entity.getLook(partialTicks);
            float eyeHeight = entity.getEyeHeight();
            int r = lookColor >> 16 & 255;
            int g = lookColor >> 8 & 255;
            int b = lookColor & 255;
            int a = lookColor >>> 24;
            GL11.glLineWidth(1.0F);
            Tessellator tessellator = Tessellator.getInstance();
            WorldRenderer buffer = tessellator.getWorldRenderer();
            buffer.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            buffer.pos(x, y + eyeHeight, z).color(r, g, b, a).endVertex();
            buffer.pos(x + look.xCoord * 2.0, y + eyeHeight + look.yCoord * 2.0, z + look.zCoord * 2.0).color(r, g, b, a).endVertex();
            tessellator.draw();
         }
      } finally {
         GL11.glPopAttrib();
         GlStateManager.enableTexture2D();
         GlStateManager.enableLighting();
         GlStateManager.enableCull();
         GlStateManager.disableBlend();
         GlStateManager.depthMask(true);
         GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private static double interpolate(double previous, double current, float partialTicks) {
      return previous + (current - previous) * partialTicks;
   }
}
