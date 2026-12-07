package com.cheatbreaker.client.minimap;

import com.cheatbreaker.client.util.Translations;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumChatFormatting;

public class MinimapControlsScreen extends AbstractMinimapScreen {
   public String text = "Controls";
   public int intValue = -1;
   public GuiScreen guiScreen;
   public MinimapSettings minimapSettings;

   @Override
   public void actionPerformed(GuiButton guiButton) {
      for (int i = 0; i < this.minimapSettings.keyBindings.length; i++) {
         ((GuiButton)this.getButtonList().get(i)).displayString = this.minimapSettings.getBoundKeyName(i);
      }

      if (guiButton.id == 200) {
         this.getMc().displayGuiScreen(this.guiScreen);
      } else {
         this.intValue = guiButton.id;
         guiButton.displayString = "> " + this.minimapSettings.getBoundKeyName(guiButton.id) + " <";
      }
   }

   public MinimapControlsScreen(GuiScreen guiScreen, IVoxelMap voxelMap) {
      this.guiScreen = guiScreen;
      this.minimapSettings = voxelMap.getMapOptions();
   }

   @Override
   public void keyTyped(char c, int n) throws java.io.IOException {
      if (this.intValue >= 0) {
         if (n != 1) {
            this.minimapSettings.setKeyBindingKey(this.intValue, n);
         } else if (this.intValue != 0) {
            this.minimapSettings.setKeyBindingKey(this.intValue, 0);
         }

         ((GuiButton)this.getButtonList().get(this.intValue)).displayString = this.minimapSettings.getBoundKeyName(this.intValue);
         this.intValue = -1;
         KeyBinding.resetKeyBindingArrayAndHash();
      } else {
         super.keyTyped(c, n);
      }
   }

   @Override
   public void mouseClicked(int n, int n2, int n3) throws java.io.IOException {
      if (this.intValue >= 0) {
         this.intValue = -1;
      } else {
         super.mouseClicked(n, n2, n3);
      }
   }

   public int getIntValue() {
      return this.getWidth() / 2 - 155;
   }

   @Override
   public void drawScreen(int n, int n2, float f) {
      super.run8();
      this.drawDefaultBackground();
      this.drawCenteredString(this.getFontRendererObj(), this.text, this.getWidth() / 2, 20, 16777215);
      int intValue = this.getIntValue();

      for (int i = 0; i < this.minimapSettings.keyBindings.length; i++) {
         KeyBinding binding = this.minimapSettings.keyBindings[i];
         int keyCode = binding.getKeyCode();
         String keyName = this.minimapSettings.getBoundKeyName(i);
         if (this.intValue == i) {
            keyName = EnumChatFormatting.WHITE + "> " + EnumChatFormatting.YELLOW + "???" + EnumChatFormatting.WHITE + " <";
         } else if (keyCode != 0 && (hasKeyConflict(binding, this.minimapSettings.keyBindings)
            || hasKeyConflict(binding, this.getMc().gameSettings.keyBindings))) {
            keyName = EnumChatFormatting.RED + keyName;
         }
         ((GuiButton)this.getButtonList().get(i)).displayString = keyName;
         this.drawString(this.getFontRendererObj(), this.minimapSettings.getKeyBindingLabel(i),
            intValue + i % 2 * 160 + 76, this.getHeight() / 6 + 24 * (i >> 1) + 7, -1);
      }

      this.drawCenteredString(
         this.getFontRendererObj(), Translations.translate("controls.minimap.unbind1"), this.getWidth() / 2, this.getHeight() / 6 + 115, 16777215
      );
      this.drawCenteredString(
         this.getFontRendererObj(), Translations.translate("controls.minimap.unbind2"), this.getWidth() / 2, this.getHeight() / 6 + 129, 16777215
      );
      super.drawScreen(n, n2, f);
   }

   private static boolean hasKeyConflict(KeyBinding binding, KeyBinding[] bindings) {
      for (KeyBinding other : bindings) {
         if (other != binding && other.getKeyCode() == binding.getKeyCode()) {
            return true;
         }
      }
      return false;
   }

   @Override
   public void initGui() {
      int intValue = this.getIntValue();

      for (int i = 0; i < this.minimapSettings.keyBindings.length; i++) {
         this.getButtonList()
            .add(
               new MinimapOptionButton(i, intValue + i % 2 * 160, this.getHeight() / 6 + 24 * (i >> 1), 70, 20, this.minimapSettings.getBoundKeyName(i))
            );
      }

      this.getButtonList().add(new GuiButton(200, this.getWidth() / 2 - 100, this.getHeight() / 6 + 168, Translations.translate("gui.done")));
      this.text = Translations.translate("controls.minimap.title");
   }
}
