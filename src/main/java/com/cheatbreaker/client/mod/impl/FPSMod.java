package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.mod.AbstractValueHudMod;
import com.cheatbreaker.client.mod.ValueRange;
import com.cheatbreaker.client.mod.setting.Setting;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

public class FPSMod extends AbstractValueHudMod {
   private String lastDebugText;
   public Setting showMinimumFps;
   private int minimumFps;

   @Override
   public String getStaticText() {
      return Minecraft.getDebugFPS() + (this.showMinimumFps.getBooleanValue() ? "/" + this.getIntValue() : "");
   }

   @Override
   public ValueRange getHiddenValueRange() {
      return new ValueRange(0, 1000, 3000);
   }

   public FPSMod() {
      super("FPS");
      this.setDescription("Displays your frames per second.");
      this.handleString("[144 FPS]");
   }

   @Override
   public String getDynamicText() {
      return super.getDynamicText() == null ? null : this.getStaticText();
   }

   public int getIntValue() {
      if (!Objects.equals(this.mc.debug, this.lastDebugText)) {
         this.lastDebugText = this.mc.debug;
         this.minimumFps = this.cheatBreaker.getMinimumFps();
      }
      return this.minimumFps;
   }

   public static int calculateMinimumFps(int fps, long[] frames, int index, int lastIndex) {
      if (index == lastIndex) {
         return fps;
      }

      long longestFrame = 1_000_000_000L / Math.max(fps, 1);
      long window = 0L;
      for (int i = MathHelper.normalizeAngle(index - 1, frames.length);
         i != lastIndex && window < 1_000_000_000L;
         i = MathHelper.normalizeAngle(i - 1, frames.length)) {
         longestFrame = Math.max(longestFrame, frames[i]);
         window += frames[i];
      }
      return (int)(1_000_000_000L / longestFrame);
   }

   @Override
   public Number getNumericValue() {
      return Minecraft.getDebugFPS();
   }

   @Override
   public String getLabelText() {
      return "FPS";
   }

   @Override
   public void createGeneralOptions() {
      this.showMinimumFps = new Setting(this, "Show Minimum FPS").withHierarchyParents(this.generalOptions).changeValue(false);
      super.createGeneralOptions();
   }
}
