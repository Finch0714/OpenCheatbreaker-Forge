package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.event.ClientTickEvent;
import com.cheatbreaker.client.mod.impl.SaturationMod;
import net.minecraft.client.gui.ScaledResolution;

final class ForgeSaturationMod extends SaturationMod {
   @Override
   public void onClientTickEvent(ClientTickEvent event) {
      super.onClientTickEvent(event);
      if (this.mc.thePlayer != null) {
         this.updateSaturation(this.mc.thePlayer.getFoodStats());
      }
   }

   @Override
   protected void renderFoodOverlay(ScaledResolution resolution) {
      // Forge draws this from the FOOD event so it follows the vanilla food bar.
   }
}
