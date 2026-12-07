package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ForgeViewBobbingMod extends AbstractMod {
   private final Setting cameraBobbing = new Setting(this, "View Bobbing").changeValue("Off")
      .setStringValues("Off", "On Ground", "Vanilla");
   private boolean restore;
   private boolean vanillaBobbing;

   public ForgeViewBobbingMod() {
      super("View Bobbing");
      this.setDescription("Keep vanilla view bobbing, turn it off, or allow it only on the ground.");
      this.setCategories(ModCategory.HUD, ModCategory.MISC);
   }

   @SubscribeEvent
   public void onRenderTick(TickEvent.RenderTickEvent event) {
      if (event.phase == TickEvent.Phase.END) {
         this.restoreBobbing();
         return;
      }
      this.restoreBobbing();
      Entity camera = this.mc.getRenderViewEntity();
      String mode = this.cameraBobbing.getStringValue();
      if (this.isEnabled() && camera != null && ("Off".equals(mode) || "On Ground".equals(mode) && !camera.onGround)) {
         this.vanillaBobbing = this.mc.gameSettings.viewBobbing;
         this.restore = true;
         this.mc.gameSettings.viewBobbing = false;
      }
   }

   @Override
   public void onDisable() {
      this.restoreBobbing();
      super.onDisable();
   }

   private void restoreBobbing() {
      if (this.restore) {
         this.mc.gameSettings.viewBobbing = this.vanillaBobbing;
         this.restore = false;
      }
   }
}
