package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.event.ClientTickEvent;
import com.cheatbreaker.client.event.IResourcePackEvent;
import com.cheatbreaker.client.mod.AbstractIconHudMod;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingsLevel;
import com.cheatbreaker.client.util.PackNameUtils;
import java.io.IOException;
import java.util.regex.Pattern;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;

public class PackDisplayMod extends AbstractIconHudMod {
   private static final ResourceLocation PACK_ICON = new ResourceLocation("opencheatbreaker", "dynamic/pack-display");
   private DynamicTexture iconTexture;
   public Setting packOrder;
   public Setting rotationOrder;
   public Setting stripColorFormatting;
   public String displayName;
   public Pattern allColorsPattern = Pattern.compile("(?i)§[0-9A-F]");
   public Pattern notNeutralColorsPattern = Pattern.compile("(?i)§[1-69A-E]");
   public Setting rotationInterval;
   public int ticksSinceRotation = 0;
   public Setting removeFileExtensionString;
   public int rotationIndex = 0;
   public Setting removePrefixes;

   public void onClientTickEvent(ClientTickEvent clientTickEvent) {
      this.ticksSinceRotation++;
      this.rotatePack();
   }

   public void updateIcon(IResourcePack resourcePack) {
      this.releaseIcon();
      if (resourcePack != null && this.isEnabled()) {
         try {
            this.iconTexture = new DynamicTexture(resourcePack.getPackImage());
            this.mc.getTextureManager().loadTexture(PACK_ICON, this.iconTexture);
            this.setResourceLocation2(PACK_ICON);
         } catch (IOException e) {
            this.cheatBreaker.getLogger().warn("Could not load resource pack icon", e);
         }
      }
   }

   private void releaseIcon() {
      if (this.iconTexture != null) {
         this.iconTexture.deleteGlTexture();
         this.iconTexture = null;
         this.setResourceLocation2(null);
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.releaseIcon();
   }

   public void onIResourcePackEvent(IResourcePackEvent resourcePackEvent) {
      this.updateIcon(PackNameUtils.getResourcePack(this.getPackIndex()));
      this.updateDisplayName();
   }

   public String stripColors(String str) {
      if (str == null) {
         return null;
      } else {
         return this.stripColorFormatting.getValue().equals("OFF")
            ? str
            : (this.stripColorFormatting.getValue().equals("ALL") ? this.allColorsPattern : this.notNeutralColorsPattern).matcher(str).replaceAll("§r");
      }
   }

   @Override
   public void createFormatOptions() {
      this.removeFileExtensionString = new Setting(this, "Remove file extension string")
         .setDescription("Removes the file extension suffix in an archive.")
         .changeValue(true)
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setOnUpdate(obj -> this.updateDisplayName())
         .withParents(this.formatOptions);
      this.removePrefixes = new Setting(this, "Remove prefixes")
         .setDescription("Removes ! and # prefixes from a pack.")
         .changeValue(true)
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setOnUpdate(obj -> this.updateDisplayName())
         .withParents(this.formatOptions);
      this.stripColorFormatting = new Setting(this, "Strip Color Formatting")
         .setDescription("Remove all color formatting so you can set your own color.")
         .changeValue("OFF")
         .setStringValues("OFF", "Not Neutral", "ALL")
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setOnUpdate(obj -> this.updateDisplayName())
         .withParents(this.formatOptions);
   }

   @Override
   public String getDynamicText() {
      return this.displayName;
   }

   @Override
   public void createGeneralOptions() {
      super.createGeneralOptions();
      this.packOrder = new Setting(this, "Pack Order")
         .changeValue("Bottom")
         .setStringValues("Bottom", "Top", "Rotate")
         .setCondition(() -> PackNameUtils.getActiveResourcePacks().length > 1)
         .setOnUpdate(obj -> {
            this.updateIcon(PackNameUtils.getResourcePack(this.getPackIndex()));
            this.updateDisplayName();
         })
         .withParents(this.generalOptions);
      this.rotationOrder = new Setting(this, "Rotation Order")
         .changeValue("Top-Bottom")
         .setStringValues("Top-Bottom", "Bottom-Top", "Randomized")
         .setCondition(() -> this.packOrder.getValue().equals("Rotate") && PackNameUtils.getActiveResourcePacks().length > 1)
         .setOnUpdate(obj -> {
            this.updateIcon(PackNameUtils.getResourcePack(this.getPackIndex()));
            this.updateDisplayName();
         })
         .withParents(this.generalOptions);
      this.rotationInterval = new Setting(this, "Rotation Interval")
         .changeValue(10.0F)
         .setRange(1.0F, 60.0F)
         .setUnit("s")
         .setCondition(() -> this.packOrder.getValue().equals("Rotate") && PackNameUtils.getActiveResourcePacks().length > 1)
         .withParents(this.generalOptions);
   }

   public int getPackIndex() {
      if (this.packOrder.getValue().equals("Bottom")) {
         return 0;
      }

      int lastPackIndex = Math.max(0, PackNameUtils.getActiveResourcePacks().length - 1);
      if (this.packOrder.getValue().equals("Rotate")) {
         this.rotationIndex = Math.min(this.rotationIndex, lastPackIndex);
         return this.rotationIndex;
      }
      return lastPackIndex;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.updateIcon(PackNameUtils.getResourcePack(this.getPackIndex()));
      this.updateDisplayName();
   }

   public PackDisplayMod() {
      super("Pack Display");
      this.setDescription("Displays your active Resource Pack(s).");
      this.setAuthors("canelex");
      this.handleString("Default");
      this.addEventHandler(ClientTickEvent.class, this::onClientTickEvent);
      this.addEventHandler(IResourcePackEvent.class, this::onIResourcePackEvent);
   }

   public void rotatePack() {
      if (this.packOrder.getValue().equals("Rotate") && this.ticksSinceRotation > this.rotationInterval.getFloatValue() * 20.0F) {
         int n = PackNameUtils.getActiveResourcePacks().length - 1;
         this.ticksSinceRotation = 0;
         if (n <= 0) {
            return;
         }
         switch (this.rotationOrder.getStringValue()) {
            case "Top-Bottom":
               this.rotationIndex--;
               if (this.rotationIndex < 0) {
                  this.rotationIndex = n;
               }
               break;
            case "Bottom-Top":
               this.rotationIndex++;
               if (this.rotationIndex > n) {
                  this.rotationIndex = 0;
               }
               break;
            case "Randomized":
               this.rotationIndex = (int)(Math.random() * (n + 1));
         }

         this.updateIcon(PackNameUtils.getResourcePack(this.getPackIndex()));
         this.updateDisplayName();
      }
   }

   public void updateDisplayName() {
      IResourcePack pack = PackNameUtils.getResourcePack(this.getPackIndex());
      this.displayName = pack == null ? "Default" : pack.getPackName();
      if (this.removeFileExtensionString.getBooleanValue()) {
         this.displayName = this.displayName.replace(".zip", "");
      }

      if (this.removePrefixes.getBooleanValue()) {
         this.displayName = this.displayName.replaceFirst("^[!#]+", "").trim();
         if (this.displayName.length() >= 3 && this.displayName.charAt(0) == '§' && this.displayName.charAt(2) == ' ') {
            this.displayName = this.displayName.replaceFirst(" ", "");
         }
      }

      this.displayName = this.stripColors(this.displayName);
   }

   @Override
   public String getLabelText() {
      return "Pack";
   }
}
