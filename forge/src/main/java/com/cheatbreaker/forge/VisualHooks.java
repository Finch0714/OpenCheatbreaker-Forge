package com.cheatbreaker.forge;

import com.cheatbreaker.client.mod.ForgeEnchantmentGlintMod;
import com.cheatbreaker.client.mod.ForgeEnvironmentChangerMod;
import com.cheatbreaker.client.mod.ForgeFullbrightMod;
import com.cheatbreaker.client.mod.ForgeItemPhysicsMod;
import com.cheatbreaker.client.mod.ForgeNametagMod;
import com.cheatbreaker.client.mod.ForgeZoomMod;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.opengl.GL11;

/** Static bytecode hook targets invoked by {@link VisualTransformer}. */
public final class VisualHooks {
   private static volatile ForgeEnvironmentChangerMod environmentChanger;
   private static volatile ForgeEnchantmentGlintMod enchantmentGlint;
   private static volatile ForgeNametagMod nametag;
   private static volatile ForgeItemPhysicsMod itemPhysics;
   private static volatile ForgeFullbrightMod fullbright;
   private static volatile ForgeZoomMod zoom;

   private static final String[] GLINT_CONTEXT_STACK = new String[16];
   private static int glintContextDepth;
   private static int activeGlintColor = ForgeEnchantmentGlintMod.VANILLA_GLINT_COLOR;
   private static Method renderModelMethod;
   private static Method renderEffectMethod;

   private VisualHooks() {
   }

   public static void registerMods(
      ForgeEnvironmentChangerMod env,
      ForgeEnchantmentGlintMod glint,
      ForgeNametagMod tag,
      ForgeItemPhysicsMod physics,
      ForgeFullbrightMod fb,
      ForgeZoomMod zm
   ) {
      environmentChanger = env;
      enchantmentGlint = glint;
      nametag = tag;
      itemPhysics = physics;
      fullbright = fb;
      zoom = zm;
   }

   // ---- Environment Changer ----

   public static void onServerTimeUpdate(WorldClient world, long time) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null) {
         mod.recordServerTime(time);
         if (mod.isTimeOverridden()) {
            return;
         }
      }
      world.setWorldTime(time);
   }

   public static float getWeatherRainStrength(World world, float partialTicks) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null && mod.isCustomWeatherActive()) {
         return mod.isCustomClear() ? 0.0F : 1.0F;
      }
      return world.getRainStrength(partialTicks);
   }

   public static float getRainParticleStrength(World world, float partialTicks) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null && mod.isCustomWeatherActive()) {
         return mod.isCustomRain() ? 1.0F : 0.0F;
      }
      return world.getRainStrength(partialTicks);
   }

   public static boolean canSpawnLightningBolt(BiomeGenBase biome) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null && mod.isCustomWeatherActive() && !mod.isCustomClear()) {
         return true;
      }
      return biome.canSpawnLightningBolt();
   }

   public static float getTemperatureAtHeight(WorldChunkManager manager, float temp, int y) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null && mod.isCustomWeatherActive()) {
         if (mod.isCustomRain()) {
            return 1.0F;
         }
         if (mod.isCustomSnow()) {
            return 0.0F;
         }
      }
      return manager.getTemperatureAtHeight(temp, y);
   }

   public static BlockPos getPrecipitationHeight(World world, BlockPos pos) {
      ForgeEnvironmentChangerMod mod = environmentChanger;
      if (mod != null && mod.isAllowThroughBlocks()) {
         return new BlockPos(pos.getX(), 0, pos.getZ());
      }
      return world.getPrecipitationHeight(pos);
   }

   public static double getHorizon(World world) {
      double vanilla = world.getHorizon();
      ForgeEnvironmentChangerMod mod = environmentChanger;
      return mod == null ? vanilla : mod.resolveHorizon(vanilla);
   }

   // ---- Enchantment Glint ----

   public static void pushGlintContext(String context) {
      if (glintContextDepth < GLINT_CONTEXT_STACK.length) {
         GLINT_CONTEXT_STACK[glintContextDepth] = context;
      }
      glintContextDepth++;
   }

   public static void popGlintContext() {
      if (glintContextDepth > 0) {
         glintContextDepth--;
         if (glintContextDepth < GLINT_CONTEXT_STACK.length) {
            GLINT_CONTEXT_STACK[glintContextDepth] = null;
         }
      }
   }

   public static String currentGlintContext() {
      int idx = glintContextDepth - 1;
      if (idx >= 0 && idx < GLINT_CONTEXT_STACK.length && GLINT_CONTEXT_STACK[idx] != null) {
         return GLINT_CONTEXT_STACK[idx];
      }
      return "thrown";
   }

   public static void pushTransformGlintContext(Object transformType) {
      String name = transformType == null ? "" : transformType.toString();
      if ("GUI".equals(name)) {
         pushGlintContext("inventory");
      } else if ("GROUND".equals(name)) {
         pushGlintContext("dropped");
      } else if ("FIRST_PERSON".equals(name) || "THIRD_PERSON".equals(name)) {
         pushGlintContext("held");
      } else {
         pushGlintContext("thrown");
      }
   }

   public static void preRenderItemModel(RenderItem renderItem, ItemStack stack, IBakedModel model) {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      if (mod != null && mod.shouldRenderShinyPotBehind(stack, currentGlintContext())) {
         renderShinyPot(renderItem, model, mod.getPotionGlintColor(stack, currentGlintContext()),
            mod.shinyPotsBoundary.getBooleanValue());
      }
   }

   public static void renderItemEffect(RenderItem renderItem, IBakedModel model, ItemStack stack) {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      String context = currentGlintContext();
      if (mod != null && mod.isEnabled()) {
         if (!mod.shouldRenderItemGlint(stack, context)) {
            return;
         }
         int previous = activeGlintColor;
         activeGlintColor = mod.getGlintColor(stack, context);
         try {
            invokeRenderEffect(renderItem, model);
         } finally {
            activeGlintColor = previous;
         }
      } else {
         invokeRenderEffect(renderItem, model);
      }
   }

   public static void postRenderItemModel(RenderItem renderItem, ItemStack stack, IBakedModel model) {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      if (mod != null && mod.shouldRenderShinyPotFront(stack, currentGlintContext())) {
         renderShinyPot(renderItem, model, mod.getPotionGlintColor(stack, currentGlintContext()),
            mod.shinyPotsBoundary.getBooleanValue());
      }
   }

   public static int getItemGlintColor(int vanillaColor) {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      if (mod != null && mod.isEnabled()) {
         return activeGlintColor;
      }
      return vanillaColor;
   }

   public static boolean shouldSkipArmorGlint() {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      return mod != null && !mod.shouldRenderArmorGlint();
   }

   public static void applyArmorGlintColor(float r, float g, float b, float a) {
      ForgeEnchantmentGlintMod mod = enchantmentGlint;
      if (mod != null && mod.isEnabled()) {
         int color = mod.getArmorGlintColor();
         float red = (color >> 16 & 0xFF) / 255.0F;
         float green = (color >> 8 & 0xFF) / 255.0F;
         float blue = (color & 0xFF) / 255.0F;
         GlStateManager.color(red, green, blue, a);
      } else {
         GlStateManager.color(r, g, b, a);
      }
   }

   private static void renderShinyPot(RenderItem renderItem, IBakedModel model, int color, boolean toBorder) {
      Minecraft mc = Minecraft.getMinecraft();
      GlStateManager.pushMatrix();
      GlStateManager.depthMask(false);
      GlStateManager.disableLighting();
      GlStateManager.blendFunc(768, 1);
      if (toBorder) {
         GlStateManager.scale(1.25, 1.25, 1.25);
         GlStateManager.translate(-0.1, -0.1, 0.0);
      }
      mc.getTextureManager().bindTexture(ForgeEnchantmentGlintMod.ENCHANTED_ITEM_GLINT);
      GlStateManager.matrixMode(5890);
      GlStateManager.pushMatrix();
      GlStateManager.scale(8.0F, 8.0F, 8.0F);
      float offset1 = (float)(Minecraft.getSystemTime() % 3000L) / 3000.0F / 8.0F;
      GlStateManager.translate(offset1, 0.0F, 0.0F);
      GlStateManager.rotate(-50.0F, 0.0F, 0.0F, 1.0F);
      invokeRenderModel(renderItem, model, color);
      GlStateManager.popMatrix();
      GlStateManager.pushMatrix();
      GlStateManager.scale(8.0F, 8.0F, 8.0F);
      float offset2 = (float)(Minecraft.getSystemTime() % 4873L) / 4873.0F / 8.0F;
      GlStateManager.translate(-offset2, 0.0F, 0.0F);
      GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
      invokeRenderModel(renderItem, model, color);
      GlStateManager.popMatrix();
      GlStateManager.matrixMode(5888);
      GlStateManager.blendFunc(770, 771);
      GlStateManager.enableLighting();
      GlStateManager.depthMask(true);
      mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
      GlStateManager.popMatrix();
   }

   private static void invokeRenderModel(RenderItem renderItem, IBakedModel model, int color) {
      try {
         if (renderModelMethod == null) {
            renderModelMethod = ReflectionHelper.findMethod(
               RenderItem.class, renderItem, new String[]{"renderModel", "func_175035_a"}, IBakedModel.class, int.class);
         }
         renderModelMethod.invoke(renderItem, model, color);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   private static void invokeRenderEffect(RenderItem renderItem, IBakedModel model) {
      try {
         if (renderEffectMethod == null) {
            renderEffectMethod = ReflectionHelper.findMethod(
               RenderItem.class, renderItem, new String[]{"renderEffect", "func_180451_a"}, IBakedModel.class);
         }
         renderEffectMethod.invoke(renderItem, model);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   // ---- Nametag ----

   public static boolean canRenderName(EntityLivingBase entity, boolean vanillaResult) {
      ForgeNametagMod mod = nametag;
      if (mod == null || !mod.isEnabled()) {
         return vanillaResult;
      }
      if (mod.isNametagsHidden()) {
         return false;
      }
      Minecraft mc = Minecraft.getMinecraft();
      EntityPlayerSP self = mc.thePlayer;
      boolean guiOk = Minecraft.isGuiEnabled() || mod.showNametagsWhenGuiIsHidden.getBooleanValue();
      if (!guiOk) {
         return false;
      }
      if (entity == self) {
         return mod.shownOwnNametag.getBooleanValue()
            && !entity.isInvisible()
            && entity.riddenByEntity == null
            && (mc.gameSettings.thirdPersonView != 0 || mc.currentScreen != null);
      }
      if (vanillaResult) {
         return true;
      }
      if (!Minecraft.isGuiEnabled() && mod.showNametagsWhenGuiIsHidden.getBooleanValue()) {
         if (entity instanceof EntityPlayer && entity != self) {
            Team team = entity.getTeam();
            Team selfTeam = self != null ? self.getTeam() : null;
            if (team != null) {
               Team.EnumVisible visible = team.getNameTagVisibility();
               switch (visible) {
                  case ALWAYS:
                     return true;
                  case NEVER:
                     return false;
                  case HIDE_FOR_OTHER_TEAMS:
                     return selfTeam == null || team.isSameTeam(selfTeam);
                  case HIDE_FOR_OWN_TEAM:
                     return selfTeam == null || !team.isSameTeam(selfTeam);
                  default:
                     return true;
               }
            }
         }
         return entity != mc.getRenderManager().livingPlayer
            && (self == null || !entity.isInvisibleToPlayer(self))
            && entity.riddenByEntity == null;
      }
      return false;
   }

   public static boolean renderCustomLivingLabel(
      Render<?> render, Entity entity, String text, double x, double y, double z, int maxDistance
   ) {
      ForgeNametagMod mod = nametag;
      if (mod == null || !mod.isEnabled()) {
         return false;
      }
      if (mod.isNametagsHidden()) {
         return true;
      }
      RenderManager manager = render.getRenderManager();
      if (manager == null || manager.livingPlayer == null) {
         return false;
      }
      double distSq = entity.getDistanceSqToEntity(manager.livingPlayer);
      if (distSq > (double)(maxDistance * maxDistance)) {
         return true;
      }
      FontRenderer font = render.getFontRendererFromRenderManager();
      if (font == null) {
         return false;
      }

      boolean strip = mod.stripColorFormatting.getBooleanValue();
      String display = strip ? EnumChatFormatting.getTextWithoutFormattingCodes(text) : text;
      boolean shadow = mod.textShadow.getBooleanValue();
      float scale = 0.016666668F * 1.6F;

      GlStateManager.pushMatrix();
      GlStateManager.translate((float)x, (float)y + entity.height + 0.5F, (float)z);
      GL11.glNormal3f(0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-manager.playerViewY, 0.0F, 1.0F, 0.0F);
      int viewMultiplier = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? -1 : 1;
      GlStateManager.rotate(manager.playerViewX * viewMultiplier, 1.0F, 0.0F, 0.0F);
      GlStateManager.scale(-scale, -scale, scale);
      GlStateManager.disableLighting();
      GlStateManager.depthMask(false);
      GlStateManager.disableDepth();
      GlStateManager.enableBlend();
      GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

      int halfWidth = font.getStringWidth(display) / 2;
      int verticalOffset = "deadmau5".equals(display) ? -10 : 0;

      if (mod.showBackground.getBooleanValue()) {
         int bg = mod.backgroundColor.getColorValue();
         float bgA = (bg >>> 24) / 255.0F;
         float bgR = (bg >> 16 & 0xFF) / 255.0F;
         float bgG = (bg >> 8 & 0xFF) / 255.0F;
         float bgB = (bg & 0xFF) / 255.0F;
         Tessellator tessellator = Tessellator.getInstance();
         WorldRenderer buffer = tessellator.getWorldRenderer();
         GlStateManager.disableTexture2D();
         buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);
         buffer.pos(-halfWidth - 1, -1 + verticalOffset, 0.0).color(bgR, bgG, bgB, bgA).endVertex();
         buffer.pos(-halfWidth - 1, 8 + verticalOffset, 0.0).color(bgR, bgG, bgB, bgA).endVertex();
         buffer.pos(halfWidth + 1, 8 + verticalOffset, 0.0).color(bgR, bgG, bgB, bgA).endVertex();
         buffer.pos(halfWidth + 1, -1 + verticalOffset, 0.0).color(bgR, bgG, bgB, bgA).endVertex();
         tessellator.draw();
         GlStateManager.enableTexture2D();
      }

      int customColor = mod.textColor.getColorValue();
      int translucentColor = strip ? ((Math.min(32, customColor >>> 24) << 24) | (customColor & 0x00FFFFFF)) : 553648127;
      int solidColor = strip ? customColor : -1;

      font.drawString(display, (float)(-halfWidth), (float)verticalOffset, translucentColor, shadow);
      GlStateManager.enableDepth();
      GlStateManager.depthMask(true);
      font.drawString(display, (float)(-halfWidth), (float)verticalOffset, solidColor, shadow);
      GlStateManager.enableLighting();
      GlStateManager.disableBlend();
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      GlStateManager.popMatrix();
      return true;
   }

   // ---- Item Physics ----

   public static boolean renderItemPhysics(
      RenderEntityItem renderer, EntityItem entity, double x, double y, double z, float entityYaw, float partialTicks
   ) {
      ForgeItemPhysicsMod mod = itemPhysics;
      if (mod == null || !mod.isEnabled()) {
         return false;
      }
      ItemStack stack = entity.getEntityItem();
      if (stack == null || stack.getItem() == null) {
         return false;
      }

      Minecraft mc = Minecraft.getMinecraft();
      double delta = mod.getRotationDelta();
      int seed = Item.getIdFromItem(stack.getItem()) + stack.getMetadata();
      Random random = mod.getRandom(seed);

      mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
      mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);

      GlStateManager.enableRescaleNormal();
      GlStateManager.alphaFunc(516, 0.1F);
      GlStateManager.enableBlend();
      RenderHelper.enableStandardItemLighting();
      GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
      GlStateManager.pushMatrix();

      IBakedModel model = mc.getRenderItem().getItemModelMesher().getItemModel(stack);
      boolean is3d = model.isGui3d();
      int count = mod.getModelCount(stack);

      GlStateManager.translate((float)x, (float)y, (float)z);
      if (is3d) {
         GlStateManager.scale(0.5F, 0.5F, 0.5F);
      }

      GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
      GL11.glRotatef(entity.rotationYaw, 0.0F, 0.0F, 1.0F);
      GlStateManager.translate(0.0, 0.0, is3d ? -0.08 : -0.04);

      if (is3d || mc.getRenderManager().options != null) {
         if (is3d) {
            if (!entity.onGround) {
               entity.rotationPitch = (float)(entity.rotationPitch + delta * 2.0);
            }
         } else if (!Double.isNaN(entity.posX) && !Double.isNaN(entity.posY) && !Double.isNaN(entity.posZ) && entity.worldObj != null) {
            if (entity.onGround) {
               entity.rotationPitch = 0.0F;
            } else {
               entity.rotationPitch = (float)(entity.rotationPitch + delta * 2.0);
            }
         }
         GlStateManager.rotate(entity.rotationPitch, 1.0F, 0.0F, 0.0F);
      }

      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      pushGlintContext("dropped");
      try {
         for (int i = 0; i < count; i++) {
            GlStateManager.pushMatrix();
            if (is3d) {
               if (i > 0) {
                  float ox = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                  float oy = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                  float oz = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                  GlStateManager.translate(ox, oy, oz);
               }
               mc.getRenderItem().renderItem(stack, model);
               GlStateManager.popMatrix();
            } else {
               mc.getRenderItem().renderItem(stack, model);
               GlStateManager.popMatrix();
               GlStateManager.translate(0.0F, 0.0F, 0.05375F);
            }
         }
      } finally {
         popGlintContext();
      }

      GlStateManager.popMatrix();
      GlStateManager.disableRescaleNormal();
      GlStateManager.disableBlend();
      mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
      mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
      return true;
   }

   // ---- Fullbright ----

   public static void beforeSaveOptions() {
      ForgeFullbrightMod mod = fullbright;
      if (mod != null) {
         mod.suspendForOptionsSave();
      }
   }

   public static void afterSaveOptions() {
      ForgeFullbrightMod mod = fullbright;
      if (mod != null) {
         mod.resumeAfterOptionsSave();
      }
   }

   // ---- Zoom ----

   public static float modifyZoomFov(float vanillaFov, boolean useFovSetting) {
      ForgeZoomMod mod = zoom;
      if (!useFovSetting || mod == null) {
         return vanillaFov;
      }
      return mod.modifyFov(vanillaFov);
   }
}
