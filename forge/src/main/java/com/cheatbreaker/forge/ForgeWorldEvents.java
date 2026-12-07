package com.cheatbreaker.forge;

import com.cheatbreaker.client.mod.impl.BlockOverlayMod;
import com.cheatbreaker.client.mod.impl.FOVChangerMod;
import com.cheatbreaker.client.mod.impl.TNTTimerMod;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderTNTPrimed;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

public final class ForgeWorldEvents {
   private final Minecraft mc = Minecraft.getMinecraft();
   private final BlockOverlayMod blockOverlay;
   private final FOVChangerMod fov;
   private final TNTTimerMod tntTimer;
   private boolean restoreFov;
   private float vanillaFov;

   public ForgeWorldEvents(BlockOverlayMod blockOverlay, FOVChangerMod fov, TNTTimerMod tntTimer) {
      this.blockOverlay = blockOverlay;
      this.fov = fov;
      this.tntTimer = tntTimer;
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onBlockHighlight(DrawBlockHighlightEvent event) {
      if (!this.blockOverlay.isEnabled() || event.subID != 0 || event.target == null || event.target.typeOfHit != MovingObjectType.BLOCK) {
         return;
      }
      BlockPos pos = event.target.getBlockPos();
      Block block = event.player.worldObj.getBlockState(pos).getBlock();
      Material material = block.getMaterial();
      if (material == Material.air || !event.player.worldObj.getWorldBorder().contains(pos)) {
         return;
      }
      event.setCanceled(true);
      if (this.blockOverlay.hidePlants.getBooleanValue() && (material == Material.plants || material == Material.vine)) {
         return;
      }

      block.setBlockBoundsBasedOnState(event.player.worldObj, pos);
      AxisAlignedBB bounds = block.getSelectedBoundingBox(event.player.worldObj, pos);
      if (bounds == null) {
         return;
      }
      double gap = this.blockOverlay.gap.getDoubleValue() * 0.002;
      float partial = event.partialTicks;
      AxisAlignedBB box = bounds.expand(gap, gap, gap).offset(
         -interpolate(event.player.lastTickPosX, event.player.posX, partial),
         -interpolate(event.player.lastTickPosY, event.player.posY, partial),
         -interpolate(event.player.lastTickPosZ, event.player.posZ, partial));
      GlStateManager.enableBlend();
      GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
      GlStateManager.disableTexture2D();
      GlStateManager.depthMask(false);
      GL11.glPushAttrib(GL11.GL_LINE_BIT);
      try {
         if (this.blockOverlay.overlay.getBooleanValue()) {
            int color = this.blockOverlay.overlayColor.getColorValue();
            GlStateManager.color((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F,
               (color & 255) / 255.0F, (color >>> 24) / 255.0F);
            BlockOverlayMod.render(box);
         }
         if (this.blockOverlay.outline.getBooleanValue()) {
            int color = this.blockOverlay.outlineColor.getColorValue();
            GL11.glLineWidth(this.blockOverlay.lineWidth.getFloatValue());
            if (this.blockOverlay.dashedLines.getBooleanValue()) {
               GL11.glLineStipple(Math.max(1, this.blockOverlay.lineDistance.getIntValue()), (short)0xAAAA);
               GL11.glEnable(GL11.GL_LINE_STIPPLE);
            }
            RenderGlobal.drawOutlinedBoundingBox(box, color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24);
         }
      } finally {
         GL11.glPopAttrib();
         GlStateManager.depthMask(true);
         GlStateManager.enableTexture2D();
         GlStateManager.disableBlend();
         GlStateManager.color(1, 1, 1, 1);
      }
   }

   @SubscribeEvent
   public void onFov(FOVUpdateEvent event) {
      if (!this.fov.isEnabled() || event.entity != this.mc.thePlayer) {
         return;
      }
      ItemStack active = event.entity.getItemInUse();
      float bowProgress = active != null && active.getItem() == Items.bow
         ? MathHelper.clamp_float(event.entity.getItemInUseDuration() / 20.0F, 0.0F, 1.0F) : 0.0F;
      bowProgress *= bowProgress;
      float movement = this.fov.staticFov.getBooleanValue() || this.fov.staticSwiftness.getBooleanValue()
         ? 1.0F : event.newfov / (1.0F - bowProgress * 0.15F);
      float aiming = 1.0F - bowProgress * this.fov.aimingMultiplier.getFloatValue();
      event.newfov = movement * aiming;
   }

   @SubscribeEvent
   public void onRenderTick(TickEvent.RenderTickEvent event) {
      if (this.restoreFov) {
         this.mc.gameSettings.fovSetting = this.vanillaFov;
         this.restoreFov = false;
      }
      if (event.phase != TickEvent.Phase.START || !this.fov.isEnabled() || this.mc.thePlayer == null
         || this.mc.getRenderViewEntity() != this.mc.thePlayer) {
         return;
      }
      EntityPlayerSP player = this.mc.thePlayer;
      int degrees = this.fov.defaultFov.getIntValue();
      if (player.isPotionActive(Potion.moveSpeed)) {
         degrees = this.fov.speedFov.getIntValue();
      }
      if (player.isPotionActive(Potion.moveSlowdown)) {
         degrees = this.fov.slownessFov.getIntValue();
      }
      if (player.capabilities.isFlying) {
         degrees = this.fov.flyingFov.getIntValue();
      }
      if (player.isSprinting()) {
         degrees = this.fov.sprintingFov.getIntValue();
      }
      this.vanillaFov = this.mc.gameSettings.fovSetting;
      this.restoreFov = true;
      this.mc.gameSettings.fovSetting = degrees;
   }

   @SubscribeEvent
   public void onWorldRender(RenderWorldLastEvent event) {
      Entity camera = this.mc.getRenderViewEntity();
      if (!this.tntTimer.isEnabled() || this.mc.gameSettings.hideGUI || this.mc.theWorld == null || !(camera instanceof EntityLivingBase)) {
         return;
      }
      float partial = event.partialTicks;
      double x = interpolate(camera.lastTickPosX, camera.posX, partial);
      double y = interpolate(camera.lastTickPosY, camera.posY, partial);
      double z = interpolate(camera.lastTickPosZ, camera.posZ, partial);
      RenderManager manager = this.mc.getRenderManager();
      boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
      boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
      try {
         for (Entity entity : this.mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityTNTPrimed) || entity.isDead || camera.getDistanceSqToEntity(entity) > 4095.0
               || !((EntityLivingBase)camera).canEntityBeSeen(entity)) {
               continue;
            }
            Render<?> renderer = manager.getEntityRenderObject(entity);
            if (renderer instanceof RenderTNTPrimed) {
               this.tntTimer.render((RenderTNTPrimed)renderer, (EntityTNTPrimed)entity,
                  interpolate(entity.lastTickPosX, entity.posX, partial) - x,
                  interpolate(entity.lastTickPosY, entity.posY, partial) - y,
                  interpolate(entity.lastTickPosZ, entity.posZ, partial) - z, partial);
            }
         }
      } finally {
         if (!lighting) {
            GlStateManager.disableLighting();
         }
         if (blending) {
            GlStateManager.enableBlend();
         }
      }
   }

   private static double interpolate(double previous, double current, float partial) {
      return previous + (current - previous) * partial;
   }
}
