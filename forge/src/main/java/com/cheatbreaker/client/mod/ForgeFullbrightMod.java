package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;

public class ForgeFullbrightMod extends AbstractMod {
   private static final float MAX_GAMMA = 15.0F;

   public final Setting brightness;
   private boolean overridingGamma;
   private float originalGamma = 1.0F;
   private boolean suspendedForSave;

   public ForgeFullbrightMod() {
      super("Fullbright");
      this.setDescription("Increases gamma so dark areas are completely visible.");
      this.setLabel("Fullbright", 1.0F);
      this.setCategories(ModCategory.MISC);
      this.setEnabledByDefault(false);
      this.brightness = new Setting(this, "Brightness")
         .changeValue(100.0F)
         .setRange(10.0F, 100.0F)
         .setUnit("%")
         .setOnUpdate(obj -> {
            if (this.isEnabled()) {
               this.applyGamma();
            }
         });
      Runtime.getRuntime().addShutdownHook(new Thread(this::restoreOriginalGamma, "OpenCheatBreaker-FullbrightRestore"));
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.applyGamma();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.restoreOriginalGamma();
   }

   public void onTick() {
      if (this.isEnabled()) {
         if (!this.suspendedForSave) {
            this.applyGamma();
         }
      } else if (this.overridingGamma) {
         this.restoreOriginalGamma();
      }
   }

   public void suspendForOptionsSave() {
      if (this.overridingGamma && this.mc != null && this.mc.gameSettings != null) {
         this.suspendedForSave = true;
         this.mc.gameSettings.gammaSetting = this.originalGamma;
      }
   }

   public void resumeAfterOptionsSave() {
      if (this.suspendedForSave) {
         this.suspendedForSave = false;
         if (this.isEnabled() && this.mc != null && this.mc.gameSettings != null) {
            this.mc.gameSettings.gammaSetting = this.computeTargetGamma();
         }
      }
   }

   public void restoreOriginalGamma() {
      if (this.overridingGamma && this.mc != null && this.mc.gameSettings != null) {
         this.mc.gameSettings.gammaSetting = this.originalGamma;
         this.overridingGamma = false;
         this.suspendedForSave = false;
      }
   }

   private void applyGamma() {
      if (this.mc == null || this.mc.gameSettings == null) {
         return;
      }
      if (!this.overridingGamma) {
         float current = this.mc.gameSettings.gammaSetting;
         this.originalGamma = current > 1.5F ? 1.0F : current;
         this.overridingGamma = true;
      }
      this.mc.gameSettings.gammaSetting = this.computeTargetGamma();
   }

   private float computeTargetGamma() {
      float pct = Math.max(0.0F, Math.min(100.0F, this.brightness.getFloatValue())) / 100.0F;
      return 1.0F + (MAX_GAMMA - 1.0F) * pct;
   }
}
