package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.ui.component.ColorSwatch;
import com.cheatbreaker.client.ui.component.KeybindComponent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

/** Global settings supported by the shared Mods screen in Forge. */
public final class KeybindSettings {
   public final List<Setting> allSettings = new ArrayList<>();
   public final List<ColorSwatch> savedColors = new ArrayList<>();
   public final List<ColorSwatch> recentColors = new ArrayList<>();
   public ModCategory modCategory = ModCategory.ALL;

   // The global config owns this binding. The runtime binding stays outside Minecraft's Controls list.
   private final KeyBinding openMods = new KeyBinding("Open Menu", Keyboard.KEY_NONE, "CheatBreaker Client");
   public final Setting openModsKeybind = new OpenModsSetting(this.allSettings)
      .setDescription("Opens the Mods screen in game. Choose a keyboard key.")
      .changeValue(Keyboard.KEY_RSHIFT).setMouseBind(false);
   public final Setting guiBlur = setting("GUI Blur").setDescription("Blurs the mods menu background.").changeValue(false);
   public final Setting hideWhenClickedOff = setting("Hide When Clicked Off").changeValue(false);
   public final Setting modList = setting("Mod List").changeValue("Normal").setStringValues("Normal", "Compact");
   public final Setting logoAnimation = setting("Logo Animation").changeValue("Original").setStringValues("New", "Original", "None");
   public final Setting customizationLevel = setting("Customization Level").changeValue("Advanced").setStringValues("Simple", "Medium", "Advanced");
   public final Setting showModNameGui = setting("Show Mod Name (GUI)").changeValue(true);
   public final Setting snapModsToOtherModsGui = setting("Snap mods to other mods (GUI)").changeValue(true);
   public final Setting snappingStrength = setting("Snapping Strength").changeValue(2.0F).setRange(1.0F, 10.0F).setUnit("px");
   public final Setting searchForSettingsInMods = setting("Search for Settings in Mods").changeValue(true);
   public final Setting bypassCustomizationLevel = setting("Bypass Customization Level").changeValue(true);
   public final Setting useLegacyScaling = setting("Use Legacy Scaling").changeValue(false);
   public final Setting modScale = setting("Mod Scale").changeValue("Default").setStringValues("Default", "Small", "Normal", "Large", "Auto");
   public final Setting modScaleMultiplier = setting("Mod Scale Multiplier").changeValue(1.0F).setRange(0.25F, 2.0F).setUnit("x");
   public final Setting applyDefaultColorWhenEnablingMods = setting("Apply Default Color When Enabling Mods").changeValue(false);
   public final Setting textColor = setting("Text Color").changeValue(0xFFFFFFFF).setRange(Integer.MIN_VALUE, Integer.MAX_VALUE);

   public boolean consumeOpenModsPress() {
      int key = this.openModsKeybind.getIntValue();
      if (!isAvailableKeyboardKey(key)) {
         key = isAvailableKeyboardKey(Keyboard.KEY_RSHIFT) ? Keyboard.KEY_RSHIFT : Keyboard.KEY_NONE;
      }
      if (key != this.openMods.getKeyCode()) {
         while (this.openMods.isPressed()) {
            // Discard presses queued for the previous key.
         }
         this.openMods.setKeyCode(key);
         KeyBinding.resetKeyBindingArrayAndHash();
      }
      return this.openMods.isPressed();
   }

   private static boolean isAvailableKeyboardKey(int key) {
      if (key <= Keyboard.KEY_NONE || key >= Keyboard.KEYBOARD_SIZE || key == Keyboard.KEY_ESCAPE || Keyboard.getKeyName(key) == null) {
         return false;
      }
      for (KeyBinding binding : Minecraft.getMinecraft().gameSettings.keyBindings) {
         if (binding.getKeyCode() == key) {
            return false;
         }
      }
      return true;
   }

   private static final class OpenModsSetting extends Setting implements KeybindComponent.SingleKeySetting {
      private OpenModsSetting(List<Setting> settings) {
         super(settings, "Open Mods Screen Keybind");
      }

      @Override
      public boolean canBindKey(int key) {
         return isAvailableKeyboardKey(key);
      }
   }

   private Setting setting(String name) {
      return new Setting(this.allSettings, name);
   }

   public Setting getCurrentMenu() {
      return null;
   }

   public boolean isColorSaved(int color) {
      return this.savedColors.stream().anyMatch(swatch -> swatch.color == color);
   }

   public void removeSavedColor(int color) {
      this.savedColors.removeIf(swatch -> swatch.color == color);
   }
}
