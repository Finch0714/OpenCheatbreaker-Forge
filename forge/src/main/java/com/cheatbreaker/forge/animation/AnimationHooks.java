package com.cheatbreaker.forge.animation;

import com.cheatbreaker.client.mod.ForgeAnimationsMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFurnace;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockVine;
import net.minecraft.block.BlockWeb;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

public final class AnimationHooks {
   private AnimationHooks() {
   }

   public static float swing(EntityLivingBase entity, float partialTicks) {
      float vanilla = entity.getSwingProgress(partialTicks);
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return mod != null && entity instanceof EntityPlayerSP ? mod.visualSwing((EntityPlayerSP) entity, vanilla, partialTicks) : vanilla;
   }

   public static void showMiss(int cooldown) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      if (cooldown > 0 && mod != null) {
         mod.animateMiss();
      }
   }

   public static float useSwing(float swing) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return mod != null && mod.blockHittingAnimation.getBooleanValue() ? swing : 0.0F;
   }

   public static boolean block() {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      if (mod == null || !mod.blockAnimation.getBooleanValue()) {
         return false;
      }
      GlStateManager.translate(-0.5F, 0.2F, 0.0F);
      GlStateManager.rotate(30.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-80.0F, 1.0F, 0.0F, 0.0F);
      GlStateManager.rotate(60.0F, 0.0F, 1.0F, 0.0F);
      return true;
   }

   public static boolean consume(AbstractClientPlayer player, float partialTicks) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      ItemStack stack = player.getItemInUse();
      if (mod == null || !mod.consumeAnimation.getBooleanValue() || stack == null || stack.getMaxItemUseDuration() <= 0) {
         return false;
      }
      float remaining = player.getItemInUseCount() - partialTicks + 1.0F;
      float fraction = remaining / stack.getMaxItemUseDuration();
      if (1.0F - fraction > 0.2F) {
         float bob = MathHelper.abs(MathHelper.cos(remaining / 4.0F * (float) Math.PI) * 0.1F);
         GlStateManager.translate(0.0F, bob, 0.0F);
      }
      float pose = 1.0F - (float) Math.pow(fraction, 27.0D);
      GlStateManager.translate(pose * 0.6F, pose * -0.5F, 0.0F);
      GlStateManager.rotate(pose * 90.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(pose * 10.0F, 1.0F, 0.0F, 0.0F);
      GlStateManager.rotate(pose * 30.0F, 0.0F, 0.0F, 1.0F);
      return true;
   }

   public static boolean bow(float partialTicks, AbstractClientPlayer player) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      ItemStack stack = player.getItemInUse();
      if (mod == null || !mod.bowPullback.getBooleanValue() || stack == null) {
         return false;
      }
      GlStateManager.rotate(-18.0F, 0.0F, 0.0F, 1.0F);
      GlStateManager.rotate(-12.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
      GlStateManager.translate(-0.9F, 0.2F, 0.0F);
      float elapsed = stack.getMaxItemUseDuration() - (player.getItemInUseCount() - partialTicks + 1.0F);
      float draw = elapsed / 20.0F;
      draw = Math.min((draw * draw + draw * 2.0F) / 3.0F, 1.0F);
      if (draw > 0.1F) {
         float bob = MathHelper.sin((elapsed - 0.1F) * 1.3F) * 0.01F * (draw - 0.1F);
         GlStateManager.translate(0.0F, bob, 0.0F);
      }
      GlStateManager.translate(0.0F, 0.0F, draw * 0.1F);
      GlStateManager.rotate(-335.0F, 0.0F, 0.0F, 1.0F);
      GlStateManager.rotate(-50.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.translate(0.0F, 0.5F, 0.0F);
      GlStateManager.scale(1.0F, 1.0F, 1.0F + draw * 0.2F);
      GlStateManager.translate(0.0F, -0.5F, 0.0F);
      GlStateManager.rotate(50.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(335.0F, 0.0F, 0.0F, 1.0F);
      return true;
   }

   public static boolean reequip(Item item, ItemStack previous, ItemStack current, boolean slotChanged) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      if (mod != null && mod.itemSwitchingAnimation.getBooleanValue() && !slotChanged
         && previous.getItem() == current.getItem() && previous.getItemDamage() == current.getItemDamage()) {
         return false;
      }
      return item.shouldCauseReequipAnimation(previous, current, slotChanged);
   }

   public static float eyeHeight(Entity camera, float partialTicks) {
      float vanilla = camera.getEyeHeight();
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return mod != null && camera instanceof EntityPlayerSP && !((EntityPlayerSP) camera).isPlayerSleeping()
         ? mod.eyeHeight((EntityPlayerSP) camera, vanilla, partialTicks) : vanilla;
   }

   public static void renderHeldItem(ItemRenderer renderer, EntityLivingBase entity, ItemStack stack, TransformType type) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      if (mod != null && stack != null && !(stack.getItem() instanceof ItemMap)) {
         if (type == TransformType.FIRST_PERSON) {
            type = firstPersonPose(mod, stack);
         } else if (type == TransformType.THIRD_PERSON) {
            thirdPersonPose(mod, entity, stack);
         }
      }
      renderer.renderItem(entity, stack, type);
   }

   private static TransformType firstPersonPose(ForgeAnimationsMod mod, ItemStack stack) {
      TransformType type = TransformType.FIRST_PERSON;
      Item item = stack.getItem();
      if (item == Items.fishing_rod) {
         if (!mod.rodPosition.getBooleanValue()) {
            return type;
         }
         GlStateManager.translate(0.08F, -0.027F, -0.025F);
      }
      if (mod.firstPersonItemPositions.getBooleanValue()) {
         GlStateManager.translate(-0.01F, 0.002F, 0.0005F);
         if (item instanceof ItemBlock) {
            Block block = ((ItemBlock) item).getBlock();
            if (block instanceof BlockCarpet || block instanceof BlockSnow) {
               GlStateManager.translate(0.015F, -0.331F, -0.0005F);
            } else if (hasFlatBlockPose(block)) {
               GlStateManager.translate(0.0F, 0.0F, 0.0005F);
            } else {
               GlStateManager.translate(0.015F, -0.004F, -0.0005F);
               if (!(block instanceof BlockFurnace || block instanceof BlockDispenser || block instanceof BlockPumpkin
                  || block instanceof BlockChest || block instanceof BlockEnderChest || block instanceof BlockFence
                  || block instanceof BlockFenceGate)) {
                  GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
               }
            }
         }
      }
      if (!mod.itemTransformations.getBooleanValue() || Minecraft.getMinecraft().getRenderItem().shouldRenderItemIn3D(stack)) {
         return type;
      }
      // Keep the active use pose controlled by its corresponding setting.
      switch (stack.getItemUseAction()) {
         case BLOCK:
            if (!mod.blockAnimation.getBooleanValue()) return type;
            break;
         case BOW:
            if (!mod.bowPullback.getBooleanValue()) return type;
            break;
         case EAT:
         case DRINK:
            if (!mod.consumeAnimation.getBooleanValue()) return type;
            break;
         default:
            if (!mod.firstPersonItemPositions.getBooleanValue() && item != Items.fishing_rod) return type;
      }
      if (item.shouldRotateAroundWhenRendering()) {
         GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
      }
      GlStateManager.translate(0.58800083F, 0.06999986F, -0.77000016F);
      GlStateManager.scale(1.5F, 1.5F, 1.5F);
      GlStateManager.rotate(50.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(335.0F, 0.0F, 0.0F, 1.0F);
      GlStateManager.translate(-0.9375F, -0.0625F, 0.0F);
      GlStateManager.scale(-1.0F, 1.0F, -1.0F);
      return TransformType.NONE;
   }

   private static void thirdPersonPose(ForgeAnimationsMod mod, EntityLivingBase entity, ItemStack stack) {
      if (entity instanceof EntityPlayer && ((EntityPlayer) entity).isBlocking()) {
         if (mod.thirdPersonBlockAnimation.getBooleanValue()) {
            GlStateManager.translate(-0.15F, -0.2F, 0.0F);
            GlStateManager.rotate(70.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.119F, 0.2F, -0.024F);
         }
         if (mod.firstPersonItemPositions.getBooleanValue()) {
            GlStateManager.rotate(20.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(10.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.072F, 0.035F, 0.0F);
            if (entity.isSneaking()) {
               GlStateManager.translate(-0.033F, -0.0035F, 0.05F);
            }
         }
      }
      if (!mod.thirdPersonItemPositions.getBooleanValue()) {
         return;
      }
      GlStateManager.translate(-0.01F, 0.002F, 0.0005F);
      Item item = stack.getItem();
      if (item instanceof ItemBlock) {
         Block block = ((ItemBlock) item).getBlock();
         if (hasFlatBlockPose(block)) {
            flatThirdPersonPose();
         } else {
            GlStateManager.translate(0.01F, 0.0F, 0.0F);
            GlStateManager.rotate(5.0F, 1.0F, 0.0F, 0.0F);
            if ((block instanceof BlockChest || block instanceof BlockEnderChest) && entity.isSneaking()) {
               GlStateManager.translate(0.0F, -0.35F, 0.0F);
            }
         }
      } else if (item instanceof ItemBow) {
         GlStateManager.translate(0.03F, -0.0225F, -0.05F);
         rotateItem(-13.0F, -10.0F, 8.0F);
      } else if (item.shouldRotateAroundWhenRendering()) {
         GlStateManager.translate(0.026F, -0.051F, 0.03F);
         rotateItem(2.0F, 20.0F, 8.0F);
         GlStateManager.scale(1.1F, 1.1F, 1.1F);
      } else if (item.isFull3D()) {
         GlStateManager.translate(0.004F, 0.027F, 0.06F);
         rotateItem(-2.0F, -20.0F, 6.5F);
         GlStateManager.scale(1.1F, 1.1F, 1.1F);
      } else if (item instanceof ItemSkull) {
         GlStateManager.rotate(15.0F, 1.0F, 0.0F, 0.0F);
      } else {
         flatThirdPersonPose();
      }
   }

   private static boolean hasFlatBlockPose(Block block) {
      return block instanceof BlockLadder || block instanceof BlockPane || block instanceof BlockRailBase
         || block instanceof BlockVine || block instanceof BlockWeb || block instanceof BlockLever
         || block instanceof BlockBush || block instanceof BlockTorch || block instanceof BlockTripWireHook;
   }

   private static void flatThirdPersonPose() {
      GlStateManager.translate(0.004F, 0.15F, -0.02F);
      rotateItem(-15.0F, -15.0F, 193.0F);
   }

   private static void rotateItem(float yaw, float pitch, float roll) {
      GlStateManager.rotate(yaw, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
      GlStateManager.rotate(roll, 0.0F, 0.0F, 1.0F);
   }

   public static float blockArmAngle(float angle, Entity entity) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return mod != null && mod.thirdPersonBlockAnimation.getBooleanValue() && entity instanceof EntityPlayer ? 0.0F : angle;
   }

   public static void droppedRotation(float angle, float x, float y, float z, boolean model3d) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      String direction = mod == null ? "Default" : mod.droppedItemDirection.getStringValue();
      if (model3d || "Default".equals(direction)) {
         GlStateManager.rotate(angle, x, y, z);
         return;
      }
      RenderManager camera = Minecraft.getMinecraft().getRenderManager();
      GlStateManager.rotate(180.0F - camera.playerViewY, 0.0F, 1.0F, 0.0F);
      if ("Face Player".equals(direction)) {
         GlStateManager.rotate(-camera.playerViewX, 1.0F, 0.0F, 0.0F);
      }
   }

   public static boolean flashHearts(boolean flashing) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return flashing && (mod == null || !mod.healthBarFlashing.getBooleanValue());
   }

   public static float hitAlpha(float alpha) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return mod != null && mod.hitColorBrightness.getBooleanValue() ? alpha * 0.73F : alpha;
   }

   public static boolean combineArmor(boolean vanilla) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      return vanilla || mod != null && mod.hitColorArmor.getBooleanValue();
   }

   public static void glintRotation(float angle, float x, float y, float z, boolean secondPass) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      if (mod == null || !mod.oldEnchantmentGlint.getBooleanValue()) {
         GlStateManager.rotate(angle, x, y, z);
         return;
      }
      if (secondPass) {
         GlStateManager.rotate(150.0F, 0.0F, 1.0F, 0.0F);
      }
      GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
   }

   public static void glintSecondTranslation(float x, float y, float z) {
      ForgeAnimationsMod mod = ForgeAnimationsMod.active();
      GlStateManager.translate(mod != null && mod.oldEnchantmentGlint.getBooleanValue() ? -x : x, y, z);
   }
}
