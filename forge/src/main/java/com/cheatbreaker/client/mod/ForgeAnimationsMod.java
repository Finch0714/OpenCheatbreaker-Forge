package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.impl.AnimationSettings;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ForgeAnimationsMod extends AnimationSettings {
   private static ForgeAnimationsMod instance;
   private EntityPlayerSP player;
   private float previousEyeHeight;
   private float eyeHeight;
   private int swingAge;
   private int swingDuration;
   private int missSwingAge;
   private int missSwingDuration;

   public ForgeAnimationsMod() {
      this.hitColorArmorGlint.setCondition(() -> false);
      this.setEnabledByDefault(true);
      instance = this;
   }

   public static ForgeAnimationsMod active() {
      return instance != null && instance.isEnabled() ? instance : null;
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }

      EntityPlayerSP current = this.mc.thePlayer;
      if (!this.isEnabled() || current == null) {
         this.player = null;
         this.swingDuration = 0;
         this.missSwingDuration = 0;
         return;
      }
      if (current != this.player) {
         this.player = current;
         this.previousEyeHeight = this.eyeHeight = current.getEyeHeight();
         this.swingDuration = 0;
         this.missSwingDuration = 0;
      }
      if (this.missSwingDuration > 0 && ++this.missSwingAge >= this.missSwingDuration) {
         this.missSwingDuration = 0;
      }
      this.previousEyeHeight = this.eyeHeight;
      float target = current.getEyeHeight();
      this.eyeHeight = this.longerUnsneak.getBooleanValue() && !current.isSneaking() && !current.isPlayerSleeping()
         && target > this.eyeHeight ? target - 0.4F * (target - this.eyeHeight) : target;

      boolean using = current.isUsingItem() && this.mc.currentScreen == null && !this.mc.isGamePaused();
      if (!using) {
         this.swingDuration = 0;
         return;
      }
      if (this.swingDuration > 0 && ++this.swingAge >= this.swingDuration) {
         this.swingDuration = 0;
      }
      if (!this.mc.gameSettings.keyBindAttack.isKeyDown() || !current.capabilities.allowEdit) {
         return;
      }
      MovingObjectPosition targetBlock = this.mc.objectMouseOver;
      if (targetBlock == null || targetBlock.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
         || this.mc.theWorld.isAirBlock(targetBlock.getBlockPos())) {
         return;
      }
      if (this.punchingDuringUsage.getBooleanValue() && this.swingDuration == 0) {
         this.swingDuration = this.swingLength(current);
         this.swingAge = 0;
      }
      if (this.punchingDuringUsage.getBooleanValue() && this.punchingDuringUsageParticles.getBooleanValue()) {
         this.mc.effectRenderer.addBlockHitEffects(targetBlock.getBlockPos(), targetBlock);
      }
   }

   public float eyeHeight(EntityPlayerSP entity, float vanillaHeight, float partialTicks) {
      return entity == this.player && this.smoothSneaking.getBooleanValue()
         ? this.previousEyeHeight + (this.eyeHeight - this.previousEyeHeight) * partialTicks : vanillaHeight;
   }

   public float visualSwing(EntityPlayerSP entity, float vanillaSwing, float partialTicks) {
      if (entity != this.player) {
         return vanillaSwing;
      }
      if (this.swingDuration > 0 && entity.isUsingItem() && this.punchingDuringUsage.getBooleanValue()) {
         return (this.swingAge + partialTicks) / this.swingDuration;
      }
      if (this.missSwingDuration > 0 && !entity.isSwingInProgress && !"Do Nothing".equals(this.missPenaltyBehavior.getStringValue())) {
         return (this.missSwingAge + partialTicks) / this.missSwingDuration;
      }
      return vanillaSwing;
   }

   public void animateMiss() {
      String behavior = this.missPenaltyBehavior.getStringValue();
      EntityPlayerSP current = this.mc.thePlayer;
      if (current != this.player || current == null || "Do Nothing".equals(behavior)) {
         return;
      }
      if (this.missSwingDuration == 0 || this.missSwingAge >= this.missSwingDuration / 2) {
         this.missSwingAge = 0;
         this.missSwingDuration = this.swingLength(current);
      }
      MovingObjectPosition target = this.mc.objectMouseOver;
      if (!"Swing and Particles".equals(behavior) || target == null || !(target.entityHit instanceof EntityLivingBase)) {
         return;
      }
      EntityLivingBase hit = (EntityLivingBase) target.entityHit;
      if (current.fallDistance > 0.0F && !current.onGround && !current.isOnLadder() && !current.isInWater()
         && !current.isPotionActive(Potion.blindness) && current.ridingEntity == null) {
         this.mc.effectRenderer.emitParticleAtEntity(hit, EnumParticleTypes.CRIT);
      }
      if (EnchantmentHelper.func_152377_a(current.getHeldItem(), hit.getCreatureAttribute()) > 0.0F) {
         this.mc.effectRenderer.emitParticleAtEntity(hit, EnumParticleTypes.CRIT_MAGIC);
      }
   }

   private int swingLength(EntityPlayerSP entity) {
      if (entity.isPotionActive(Potion.digSpeed)) {
         return Math.max(1, 5 - entity.getActivePotionEffect(Potion.digSpeed).getAmplifier());
      }
      if (entity.isPotionActive(Potion.digSlowdown)) {
         return 8 + entity.getActivePotionEffect(Potion.digSlowdown).getAmplifier() * 2;
      }
      return 6;
   }
}
