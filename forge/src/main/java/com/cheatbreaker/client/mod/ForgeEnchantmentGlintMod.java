package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class ForgeEnchantmentGlintMod extends AbstractMod {
   public static final int VANILLA_GLINT_COLOR = -8372020;
   public static final ResourceLocation ENCHANTED_ITEM_GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");

   private final Map<Integer, Integer> potionColorCache = new HashMap<>();

   public final GlintSettings inventory;
   public final Setting potionOptions;
   public final Setting showPotionColor;
   public final Setting onlyRenderPotionGlint;
   public final Setting excludePotionGlint;
   public final Setting shinyPots;
   public final Setting renderGlintBehindPotion;
   public final Setting shinyPotsBoundary;
   public final GlintSettings dropped;
   public final GlintSettings thrown;
   public final GlintSettings held;
   public final GlintSettings armor;

   public ForgeEnchantmentGlintMod() {
      super("Enchantment Glint");
      this.setApplyDefaultColorOnEnable(false);
      this.inventory = new GlintSettings("Inventory");
      this.potionOptions = new SettingGroup(this, "Potion Options").changeValue(true);
      this.showPotionColor = new Setting(this, "Show Potion Color")
         .changeValue(false)
         .withHierarchyParents(this.potionOptions);
      this.onlyRenderPotionGlint = new Setting(this, "Only Render Potion Glint")
         .changeValue(false)
         .withHierarchyParents(this.potionOptions);
      this.excludePotionGlint = new Setting(this, "Exclude Potion Glint")
         .changeValue(false)
         .withHierarchyParents(this.potionOptions);
      this.shinyPots = new Setting(this, "Shiny Pots")
         .setDescription("Show a glint box around potions.")
         .changeValue(false)
         .withHierarchyParents(this.potionOptions, this.inventory.glint);
      this.renderGlintBehindPotion = new Setting(this, "Render Glint Behind Potion")
         .changeValue(false)
         .withHierarchyParents(this.shinyPots);
      this.shinyPotsBoundary = new Setting(this, "Shiny Pots Boundary")
         .changeValue(true)
         .setToggleTexts("To Border", "Entire Slot")
         .withHierarchyParents(this.shinyPots);
      this.dropped = new GlintSettings("Dropped");
      this.thrown = new GlintSettings("Thrown");
      this.held = new GlintSettings("Held");
      this.armor = new GlintSettings("Armor");
      this.setIcon(new ResourceLocation("client/icons/mods/ench_sword.png"), 32, 32);
      this.setDescription("Customize the enchantment glint and/or enable shiny pots overlay.");
      this.setCategories(ModCategory.MISC);
      this.setEnabledByDefault(true);
   }

   public boolean shouldRenderItemGlint(ItemStack stack, String context) {
      if (!this.isEnabled() || stack == null || stack.getItem() == null) {
         return true;
      }
      boolean isInventory = "inventory".equals(context);
      boolean isPotion = stack.getItem() instanceof ItemPotion;
      if (isInventory) {
         if (isPotion && this.excludePotionGlint.getBooleanValue()) {
            return false;
         }
         if (!isPotion && this.onlyRenderPotionGlint.getBooleanValue()) {
            return false;
         }
         if (isPotion && this.shinyPots.getBooleanValue() && this.renderGlintBehindPotion.getBooleanValue()) {
            return false;
         }
         return this.inventory.glint.getBooleanValue();
      }
      if ("dropped".equals(context)) {
         return this.dropped.glint.getBooleanValue();
      }
      if ("held".equals(context)) {
         return this.held.glint.getBooleanValue();
      }
      return this.thrown.glint.getBooleanValue();
   }

   public boolean shouldRenderShinyPotBehind(ItemStack stack, String context) {
      return this.isEnabled()
         && "inventory".equals(context)
         && this.inventory.glint.getBooleanValue()
         && this.shinyPots.getBooleanValue()
         && this.renderGlintBehindPotion.getBooleanValue()
         && stack != null
         && stack.getItem() instanceof ItemPotion;
   }

   public boolean shouldRenderShinyPotFront(ItemStack stack, String context) {
      return this.isEnabled()
         && "inventory".equals(context)
         && this.inventory.glint.getBooleanValue()
         && this.shinyPots.getBooleanValue()
         && !this.renderGlintBehindPotion.getBooleanValue()
         && stack != null
         && stack.getItem() instanceof ItemPotion;
   }

   public int getGlintColor(ItemStack stack, String context) {
      if (!this.isEnabled() || stack == null || stack.getItem() == null) {
         return VANILLA_GLINT_COLOR;
      }
      if (stack.getItem() instanceof ItemPotion) {
         return this.getPotionGlintColor(stack, context);
      }
      if ("inventory".equals(context)) {
         return this.inventory.glintColor.getColorValue();
      }
      if ("dropped".equals(context)) {
         return this.dropped.glintColor.getColorValue();
      }
      if ("held".equals(context)) {
         return this.held.glintColor.getColorValue();
      }
      return this.thrown.glintColor.getColorValue();
   }

   public int getPotionGlintColor(ItemStack stack, String context) {
      if (!this.showPotionColor.getBooleanValue()) {
         if ("dropped".equals(context)) {
            return this.dropped.glintColor.getColorValue();
         }
         if ("held".equals(context)) {
            return this.held.glintColor.getColorValue();
         }
         if ("thrown".equals(context)) {
            return this.thrown.glintColor.getColorValue();
         }
         return this.inventory.glintColor.getColorValue();
      }
      int metadata = stack.getMetadata();
      return this.potionColorCache.computeIfAbsent(metadata,
         key -> Items.potionitem.getColorFromItemStack(stack, 0) | 0xFF000000);
   }

   public boolean shouldRenderArmorGlint() {
      return !this.isEnabled() || this.armor.glint.getBooleanValue();
   }

   public int getArmorGlintColor() {
      return this.armor.glintColor.getColorValue();
   }

   public final class GlintSettings {
      public final Setting glintSettings;
      public final Setting glint;
      public final Setting glintColor;

      public GlintSettings(String label) {
         this.glintSettings = new SettingGroup(ForgeEnchantmentGlintMod.this, label + " Glint Settings").changeValue(true);
         this.glint = new Setting(ForgeEnchantmentGlintMod.this, label + " Glint")
            .changeValue(true)
            .withHierarchyParents(this.glintSettings);
         this.glintColor = new Setting(ForgeEnchantmentGlintMod.this, label + " Glint Color")
            .changeValue(VANILLA_GLINT_COLOR)
            .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
            .withHierarchyParents(this.glint);
      }
   }
}
