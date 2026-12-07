package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.mod.AbstractBackgroundHudMod;

public final class WindowSizeMod extends AbstractBackgroundHudMod {
   public WindowSizeMod() {
      super("Window Size");
      this.setDescription("Displays the game window size in pixels.");
      this.handleString("[854 x 480]");
   }

   @Override
   public String getLabelText() {
      return "Window";
   }

   @Override
   public String getDynamicText() {
      return this.mc.displayWidth + " x " + this.mc.displayHeight;
   }

   @Override
   public String getDefaultFormat() {
      return "%VALUE%";
   }
}
