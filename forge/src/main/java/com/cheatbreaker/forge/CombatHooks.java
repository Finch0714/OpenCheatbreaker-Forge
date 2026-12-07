package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.EntityDoubleEvent;
import com.cheatbreaker.client.event.EntityLivingBaseFloatEvent1;
import com.cheatbreaker.client.event.EntityLivingBaseFloatEvent2;
import com.cheatbreaker.client.event.FloatEvent1;
import com.cheatbreaker.client.mod.ForgePerspectiveMod;
import com.cheatbreaker.client.mod.impl.CooldownsMod;
import com.cheatbreaker.client.mod.impl.HitColorMod;
import com.cheatbreaker.client.mod.impl.HitboxesMod;
import com.cheatbreaker.client.mod.impl.HurtCamMod;
import com.cheatbreaker.client.mod.impl.ParticlesMod;
import java.nio.FloatBuffer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;

/** Static bytecode hook targets invoked by {@link CombatTransformer}. */
public final class CombatHooks {
   private static final Random RANDOM = new Random();

   private static volatile ForgePerspectiveMod perspective;
   private static volatile HitColorMod hitColor;
   private static volatile HurtCamMod hurtCam;
   private static volatile ParticlesMod particles;
   private static volatile HitboxesMod hitboxes;
   private static volatile CooldownsMod cooldowns;

   private static boolean reentrantParticleEmit;

   private CombatHooks() {
   }

   public static void registerMods(
      ForgePerspectiveMod perspectiveMod,
      HitColorMod hitColorMod,
      HurtCamMod hurtCamMod,
      ParticlesMod particlesMod,
      HitboxesMod hitboxesMod,
      CooldownsMod cooldownsMod
   ) {
      perspective = perspectiveMod;
      hitColor = hitColorMod;
      hurtCam = hurtCamMod;
      particles = particlesMod;
      hitboxes = hitboxesMod;
      cooldowns = cooldownsMod;
   }

   // ---- Perspective (FreeLook & First Person Options) ----

   public static void onCameraMouseMove(Entity entity, float deltaYaw, float deltaPitch) {
      ForgePerspectiveMod mod = perspective;
      if (mod != null && mod.isFreeLookActive()) {
         mod.onMouseMoved(deltaYaw, deltaPitch);
         return;
      }
      entity.setAngles(deltaYaw, deltaPitch);
   }

   public static float getCameraYaw(Entity entity) {
      ForgePerspectiveMod mod = perspective;
      if (mod != null && mod.isFreeLookActive() && entity == Minecraft.getMinecraft().getRenderViewEntity()) {
         return mod.getFreeLookYaw();
      }
      return entity.rotationYaw;
   }

   public static float getCameraPitch(Entity entity) {
      ForgePerspectiveMod mod = perspective;
      if (mod != null && mod.isFreeLookActive() && entity == Minecraft.getMinecraft().getRenderViewEntity()) {
         return mod.getFreeLookPitch();
      }
      return entity.rotationPitch;
   }

   public static float getPrevCameraYaw(Entity entity) {
      ForgePerspectiveMod mod = perspective;
      if (mod != null && mod.isFreeLookActive() && entity == Minecraft.getMinecraft().getRenderViewEntity()) {
         return mod.getPrevFreeLookYaw();
      }
      return entity.prevRotationYaw;
   }

   public static float getPrevCameraPitch(Entity entity) {
      ForgePerspectiveMod mod = perspective;
      if (mod != null && mod.isFreeLookActive() && entity == Minecraft.getMinecraft().getRenderViewEntity()) {
         return mod.getPrevFreeLookPitch();
      }
      return entity.prevRotationPitch;
   }

   public static boolean applyFirstPersonTransform(float equipProgress, float swingProgress) {
      ForgePerspectiveMod mod = perspective;
      if (mod == null || !mod.isEnabled() || !mod.firstPersonOptions.getBooleanValue()) {
         return false;
      }
      boolean centered = mod.centeredSwinging.getBooleanValue();
      boolean straight = mod.straightSwinging.getBooleanValue();
      float scale = mod.staticItemScale.getFloatValue();
      if (!centered && !straight && Math.abs(scale - 0.4F) < 1.0E-4F) {
         return false;
      }
      GlStateManager.translate(centered ? 0.0F : 0.56F, -0.52F, -0.71999997F);
      GlStateManager.translate(0.0F, equipProgress * -0.6F, 0.0F);
      GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
      float sinSq = MathHelper.sin(swingProgress * swingProgress * (float)Math.PI);
      float sinSqrt = MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float)Math.PI);
      if (!straight) {
         GlStateManager.rotate(sinSq * -20.0F, 0.0F, 1.0F, 0.0F);
         GlStateManager.rotate(sinSqrt * -20.0F, 0.0F, 0.0F, 1.0F);
      }
      GlStateManager.rotate(sinSqrt * -80.0F, 1.0F, 0.0F, 0.0F);
      GlStateManager.scale(scale, scale, scale);
      return true;
   }

   // ---- Hit Color ----

   public static void applyHitColor(FloatBuffer brightnessBuffer, EntityLivingBase entity, float partialTicks) {
      HitColorMod mod = hitColor;
      if (mod == null || !mod.isEnabled() || brightnessBuffer == null || entity == null) {
         return;
      }
      if (entity.hurtTime <= 0 && entity.deathTime <= 0) {
         return;
      }
      if (!mod.enableHitColor.getBooleanValue()) {
         brightnessBuffer.clear();
         brightnessBuffer.put(0.0F);
         brightnessBuffer.put(0.0F);
         brightnessBuffer.put(0.0F);
         brightnessBuffer.put(0.0F);
         return;
      }
      float brightness = entity.getBrightness(partialTicks);
      EntityLivingBaseFloatEvent2 event = new EntityLivingBaseFloatEvent2(1.0F, 0.0F, 0.0F, 0.3F, entity, brightness);
      CheatBreaker.getInstance().getEventBus().handleEvent(event);
      brightnessBuffer.clear();
      brightnessBuffer.put(event.getFloatValue1());
      brightnessBuffer.put(event.getFloatValue2());
      brightnessBuffer.put(event.getFloatValue3());
      brightnessBuffer.put(event.getFloatValue4());
   }

   public static boolean shouldCombineArmorTextures(boolean vanilla) {
      HitColorMod mod = hitColor;
      if (mod != null && mod.isEnabled() && mod.enableHitColor.getBooleanValue() && mod.affectArmor.getBooleanValue()) {
         return true;
      }
      return vanilla;
   }

   // ---- Hurt Cam ----

   public static boolean applyHurtCameraEffect(EntityRenderer renderer, float partialTicks) {
      HurtCamMod mod = hurtCam;
      if (mod == null || !mod.isEnabled()) {
         return false;
      }
      Minecraft mc = Minecraft.getMinecraft();
      Entity viewEntity = mc.getRenderViewEntity();
      if (!(viewEntity instanceof EntityLivingBase)) {
         return false;
      }
      EntityLivingBase living = (EntityLivingBase)viewEntity;
      float hurt = living.hurtTime - partialTicks;
      EntityLivingBaseFloatEvent1 preEvent = new EntityLivingBaseFloatEvent1(partialTicks, living, 14.0F, 1.0F);
      CheatBreaker.getInstance().getEventBus().handleEvent(preEvent);
      if (preEvent.isFlag()) {
         return true;
      }

      float fullTilt = preEvent.getFloatValue3();
      if (living.getHealth() <= 0.0F) {
         float deathTime = living.deathTime + partialTicks;
         GlStateManager.rotate((40.0F - 8000.0F / (deathTime + 200.0F)) * fullTilt, 0.0F, 0.0F, 1.0F);
      }

      if (hurt < 0.0F || living.maxHurtTime <= 0) {
         return true;
      }

      float rawPhase = hurt / (float)living.maxHurtTime;
      float rawAngle = rawPhase * rawPhase * rawPhase * rawPhase * (float)Math.PI;
      FloatEvent1 tiltEvent = new FloatEvent1(rawAngle, living.attackedAtYaw);
      CheatBreaker.getInstance().getEventBus().handleEvent(tiltEvent);

      float angle = MathHelper.sin(tiltEvent.getFloatValue1());
      float attackedAtYaw = tiltEvent.getAttackedAtYaw();
      float tiltScale = preEvent.getFloatValue2() * fullTilt;
      GlStateManager.rotate(-attackedAtYaw * fullTilt, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-angle * tiltScale, 0.0F, 0.0F, 1.0F);
      GlStateManager.rotate(attackedAtYaw * fullTilt, 0.0F, 1.0F, 0.0F);
      return true;
   }

   public static void onEntitySetVelocity(Entity entity, double x, double y, double z) {
      HurtCamMod mod = hurtCam;
      if (mod == null || !mod.isEnabled() || entity == null) {
         return;
      }
      CheatBreaker.getInstance().getEventBus().handleEvent(new EntityDoubleEvent(entity, x, y, z));
   }

   // ---- Particles ----

   public static boolean shouldCreateRunningParticles() {
      ParticlesMod mod = particles;
      return mod == null || !mod.isEnabled() || mod.showSprintingParticles.getBooleanValue();
   }

   public static boolean shouldShowBlockBreakingParticles() {
      ParticlesMod mod = particles;
      return mod == null || !mod.isEnabled() || mod.showBlockBreakingParticles.getBooleanValue();
   }

   public static boolean onEmitParticleAtEntity(EffectRenderer renderer, Entity entity, EnumParticleTypes particleType) {
      if (reentrantParticleEmit) {
         return false;
      }
      ParticlesMod mod = particles;
      if (mod == null || !mod.isEnabled() || renderer == null || entity == null || particleType == null) {
         return false;
      }
      if (particleType != EnumParticleTypes.CRIT && particleType != EnumParticleTypes.CRIT_MAGIC) {
         return false;
      }
      boolean isSelf = entity == Minecraft.getMinecraft().thePlayer;
      String mode = isSelf ? mod.showWhenDamaged.getStringValue() : mod.showWhenAttacking.getStringValue();
      if ("OFF".equals(mode)) {
         return true;
      }
      if (!"Override".equals(mode)) {
         return false;
      }

      boolean isCrit = particleType == EnumParticleTypes.CRIT;
      String setting = isCrit ? mod.critParticles.getStringValue() : mod.sharpnessParticles.getStringValue();
      if ("Never".equals(setting)) {
         return true;
      }
      float multiplier = isCrit ? mod.critMultiplier.getFloatValue() : mod.sharpnessMultiplier.getFloatValue();
      int count = resolveParticleCount(multiplier);
      if (count <= 0) {
         return true;
      }
      if (count == 1) {
         return false;
      }
      reentrantParticleEmit = true;
      try {
         for (int i = 0; i < count; i++) {
            renderer.emitParticleAtEntity(entity, particleType);
         }
      } finally {
         reentrantParticleEmit = false;
      }
      return true;
   }

   public static boolean shouldSpawnEffectParticle(int particleId) {
      ParticlesMod mod = particles;
      if (mod == null || !mod.isEnabled()) {
         return true;
      }
      if (particleId == EnumParticleTypes.SPELL.getParticleID()
         || particleId == EnumParticleTypes.SPELL_INSTANT.getParticleID()) {
         return mod.showSplashParticles.getBooleanValue();
      }
      if (particleId == EnumParticleTypes.SPELL_MOB.getParticleID()
         || particleId == EnumParticleTypes.SPELL_MOB_AMBIENT.getParticleID()) {
         return mod.showActiveEffectParticles.getBooleanValue();
      }
      return true;
   }

   public static void onSpawnEffectParticle(EntityFX particle, int particleId) {
      ParticlesMod mod = particles;
      if (mod == null || !mod.isEnabled() || particle == null) {
         return;
      }
      float opacityPercent = -1.0F;
      if (particleId == EnumParticleTypes.SPELL.getParticleID()) {
         opacityPercent = mod.normalSplashOpacity.getFloatValue();
      } else if (particleId == EnumParticleTypes.SPELL_INSTANT.getParticleID()) {
         opacityPercent = mod.instantSplashOpacity.getFloatValue();
      } else if (particleId == EnumParticleTypes.SPELL_MOB.getParticleID()) {
         opacityPercent = mod.activeEffectOpacity.getFloatValue();
      } else if (particleId == EnumParticleTypes.SPELL_MOB_AMBIENT.getParticleID()) {
         opacityPercent = mod.ambientEffectOpacity.getFloatValue();
      }
      if (opacityPercent >= 0.0F) {
         particle.setAlphaF(MathHelper.clamp_float(opacityPercent / 100.0F, 0.0F, 1.0F));
      }
   }

   private static int resolveParticleCount(float multiplier) {
      if (multiplier <= 0.0F) {
         return 0;
      }
      int whole = (int)multiplier;
      float fraction = multiplier - whole;
      if (fraction > 0.0F && RANDOM.nextFloat() < fraction) {
         whole++;
      }
      return whole;
   }

   // ---- Hitboxes ----

   public static boolean shouldSuppressVanillaHitbox() {
      HitboxesMod mod = hitboxes;
      return mod != null && mod.isEnabled();
   }

   public static CooldownsMod getCooldowns() {
      return cooldowns;
   }
}
