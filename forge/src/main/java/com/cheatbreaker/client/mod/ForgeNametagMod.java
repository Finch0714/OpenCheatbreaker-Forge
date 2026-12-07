package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.event.IntEvent1;
import com.cheatbreaker.client.event.IntEvent4;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;

public class ForgeNametagMod extends AbstractMod {
   public final Setting generalOptions = new SettingGroup(this, "General Options").changeValue(true);
   public final Setting hideNametagKeybind = new Setting(this, "Hide Nametag Keybind")
      .changeValue(0)
      .setMouseBind(false)
      .withParents(this.generalOptions);
   public final Setting showBackground = new Setting(this, "Show Background")
      .changeValue(true)
      .withParents(this.generalOptions);
   public final Setting textShadow = new Setting(this, "Text Shadow")
      .changeValue(false)
      .withParents(this.generalOptions);
   public final Setting shownOwnNametag = new Setting(this, "Shown own Nametag")
      .changeValue(false)
      .withParents(this.generalOptions);
   public final Setting showNametagsWhenGuiIsHidden = new Setting(this, "Show Nametags when GUI is hidden")
      .changeValue(false)
      .withParents(this.generalOptions);
   public final Setting colorOptions = new SettingGroup(this, "Color Options").changeValue(true);
   public final Setting stripColorFormatting = new Setting(this, "Strip Color Formatting")
      .changeValue(false)
      .withParents(this.colorOptions);
   public final Setting textColor = new Setting(this, "Text Color")
      .changeValue(-1)
      .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
      .withHierarchyParents(this.stripColorFormatting);
   public final Setting backgroundColor = new Setting(this, "Background Color")
      .changeValue(1073741824)
      .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
      .withParents(this.colorOptions, this.showBackground);

   private boolean nametagsHidden;

   public ForgeNametagMod() {
      super("Nametag");
      this.setDescription("Displays the username above players.");
      this.setCategories(ModCategory.HUD);
      this.setIcon(new ResourceLocation("client/logo_white.png"), 13, 7);
      this.setIconOffsetY(-3);
      this.addEventHandler(IntEvent4.class, this::onKeyInput);
      this.addEventHandler(IntEvent1.class, this::onMouseInput);
      this.setEnabledByDefault(true);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.nametagsHidden = false;
   }

   public boolean isNametagsHidden() {
      return this.isEnabled() && this.nametagsHidden;
   }

   private void onKeyInput(IntEvent4 event) {
      if (this.mc.currentScreen != null || this.hideNametagKeybind.hasMouseBind()) {
         return;
      }
      int bound = this.hideNametagKeybind.getIntValue();
      if (bound != 0 && event.getIntValue() == bound) {
         this.nametagsHidden = !this.nametagsHidden;
      }
   }

   private void onMouseInput(IntEvent1 event) {
      if (this.mc.currentScreen != null || !this.hideNametagKeybind.hasMouseBind()) {
         return;
      }
      if (event.getEventButton() == this.hideNametagKeybind.getIntValue()) {
         this.nametagsHidden = !this.nametagsHidden;
      }
   }

   @Override
   public void renderPreview(int x, int y, int width, int height) {
      String name = this.mc.fontRendererObj.getStringWidth(this.mc.getSession().getUsername()) > 94
         ? "Steve" : this.mc.getSession().getUsername();
      int halfWidth = this.mc.fontRendererObj.getStringWidth(name) / 2;
      Gui.drawRect(
         (int)(x + width / 2.0F - halfWidth - 8.0F),
         (int)(y + height / 2.0F - 33.5F),
         (int)(x + width / 2.0F + halfWidth + 8.0F),
         (int)(y + height / 2.0F - 24.5F),
         1862270976
      );
      this.mc.fontRendererObj.drawString(name, x + width / 2.0F - halfWidth + 8.0F, y + height / 2.0F - 32.5F, -1, false);
      this.setIconOffsetX(-halfWidth);
   }
}
