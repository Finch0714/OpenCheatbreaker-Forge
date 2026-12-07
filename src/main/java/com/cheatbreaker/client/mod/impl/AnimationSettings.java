package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.mod.AbstractMod;
import com.cheatbreaker.client.mod.ModCategory;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;

public abstract class AnimationSettings extends AbstractMod {
   public final Setting positionSettings;
   public final Setting firstPersonItemPositions;
   public final Setting thirdPersonItemPositions;
   public final Setting itemTransformations;
   public final Setting bowPullback;
   public final Setting blockAnimation;
   public final Setting rodPosition;
   public final Setting thirdPersonBlockAnimation;
   public final Setting interactionSettings;
   public final Setting consumeAnimation;
   public final Setting blockHittingAnimation;
   public final Setting smoothSneaking;
   public final Setting longerUnsneak;
   public final Setting punchingDuringUsage;
   public final Setting punchingDuringUsageParticles;
   public final Setting itemSwitchingAnimation;
   public final Setting oldEnchantmentGlint;
   public final Setting hitColorArmor;
   public final Setting hitColorArmorGlint;
   public final Setting hitColorBrightness;
   public final Setting missPenaltyBehavior;
   public final Setting itemVisualSettings;
   public final Setting droppedItemDirection;
   public final Setting droppedItemSprites;
   public final Setting projectileSprites;
   public final Setting hudSettings;
   public final Setting healthBarFlashing;

   protected AnimationSettings() {
      super("Animations");
      this.setDescription("Set visuals to legacy and modern versions alike.");
      this.setLabel("1.7 <-> 1.8", 1.0F);
      this.setAuthors("OrangeMarshall (Original)", "Sk1er (Revised)", "Wyvest and Mixces (Overflow Animations)", "Microextent (2D Items)");
      this.setKeywords("1.7 Visuals", "Old Animations");
      this.setCategories(ModCategory.MISC, ModCategory.COMBAT);
      this.positionSettings = new SettingGroup(this, "Position Settings").changeValue(true);
      this.firstPersonItemPositions = new Setting(this, "First Person Item Positions")
         .changeValue(true)
         .setDescription("Change all item models to be in the same position as 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.thirdPersonItemPositions = new Setting(this, "Third Person Item Positions")
         .changeValue(true)
         .setDescription("Change all item models to be in the same position as 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.itemTransformations = new Setting(this, "Item Transformations")
         .changeValue(true)
         .setDescription("Change all item models to be in the same position as 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.bowPullback = new Setting(this, "Bow Pullback")
         .changeValue(true)
         .setDescription("Change the bow pullback animation to be like 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.blockAnimation = new Setting(this, "Block Animation")
         .changeValue(true)
         .setDescription("Change the sword block animation to be like 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.rodPosition = new Setting(this, "Rod Position")
         .changeValue(true)
         .setDescription("Change all item models to be in the same position as 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.thirdPersonBlockAnimation = new Setting(this, "3rd Person Block Animation")
         .changeValue(true)
         .setDescription("Change the 3rd person blocking animation to be like 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.positionSettings);
      this.interactionSettings = new SettingGroup(this, "Interaction Settings").changeValue(true);
      this.consumeAnimation = new Setting(this, "Consume Animation")
         .changeValue(true)
         .setDescription("Change the eating and drinking animation to look like 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.blockHittingAnimation = new Setting(this, "Block-Hitting Animation")
         .changeValue(true)
         .setDescription("Makes block hitting look much smoother, like it did in 1.7.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.smoothSneaking = new Setting(this, "Smooth Sneaking")
         .setDescription("Makes the transition between sneaking/not sneaking smooth.\\n§eCombine with longer unsneak to match 1.7.")
         .changeValue(true)
         .withParents(this.interactionSettings);
      this.longerUnsneak = new Setting(this, "Longer Unsneak")
         .changeValue(true)
         .setDescription("Makes moving up take longer than moving down\\n§eCombine with smooth sneaking to match 1.7.")
         .withHierarchyParents(this.smoothSneaking);
      this.punchingDuringUsage = new Setting(this, "Punching During Usage")
         .changeValue(true)
         .setDescription("Allows you to punch blocks whilst using an item.\\n§eVisual only.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.punchingDuringUsageParticles = new Setting(this, "Punching During Usage Particles")
         .changeValue(true)
         .setDescription("Renders particles when punching during usage.\\n§eVisual only.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.itemSwitchingAnimation = new Setting(this, "Item Switching Animation")
         .changeValue(true)
         .setDescription("Stop held items from playing the switching animation when right clicking on blocks.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.oldEnchantmentGlint = new Setting(this, "Old Enchantment Glint")
         .changeValue(true)
         .setDescription("Renders the enchantment glint in the style of 1.7's glint")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.hitColorArmor = new Setting(this, "Hit Color Armor")
         .changeValue(true)
         .setDescription("1.7: Make the hit color apply to the armor.\n1.8: Make the hit color only apply to the player skin.")
         .setOnUpdate(this::onHitColorArmorChanged)
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.hitColorArmorGlint = new Setting(this, "Hit Color Armor Glint")
         .changeValue(true)
         .setToggleTexts("1.8", "1.7")
         .withHierarchyParents(this.hitColorArmor);
      this.hitColorBrightness = new Setting(this, "Hit Color Brightness")
         .changeValue(true)
         .setDescription("Set the hit color to use 1.7's brightness system, darkening the hit color.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.interactionSettings);
      this.missPenaltyBehavior = new Setting(this, "Miss Penalty Behavior")
         .changeValue("Swing and Particles")
         .setStringValues("Do Nothing", "Show Swing", "Swing and Particles")
         .withParents(this.interactionSettings);
      this.itemVisualSettings = new SettingGroup(this, "Item Visual Settings").changeValue(true);
      this.droppedItemDirection = new Setting(this, "Dropped Item Direction")
         .changeValue("Still Bob")
         .setDescription("Changes how dropped items face the player")
         .setStringValues("Default", "Still Bob", "Face Player")
         .withParents(this.itemVisualSettings);
      this.droppedItemSprites = new Setting(this, "Dropped Item Sprites")
         .changeValue(true)
         .setDescription("Makes the items sprites like in 1.7")
         .withParents(this.itemVisualSettings)
         .setCondition(() -> false);
      this.droppedItemSprites.setOnUpdate(obj -> {
         if (this.droppedItemSprites.getBooleanValue()) {
            this.droppedItemSprites.changeValueNotify(false, false);
         }
      });
      this.projectileSprites = new Setting(this, "Projectile Sprites")
         .changeValue(true)
         .setDescription("Makes Potions, snowballs, ect. into sprites like 1.7")
         .withParents(this.itemVisualSettings)
         .setCondition(() -> false);
      this.projectileSprites.setOnUpdate(obj -> {
         if (this.projectileSprites.getBooleanValue()) {
            this.projectileSprites.changeValueNotify(false, false);
         }
      });
      this.hudSettings = new SettingGroup(this, "HUD Settings").changeValue(true);
      this.healthBarFlashing = new Setting(this, "Health Bar Flashing")
         .changeValue(true)
         .setDescription("Stops your health bar flashing when you take damage.")
         .setToggleTexts("1.8", "1.7")
         .withParents(this.hudSettings);
   }

   protected void onHitColorArmorChanged(Object value) {
   }
}
