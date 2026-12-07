package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent.OverlayType;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ForgePackTweaksMod extends AbstractMod {
   private final Setting firstPersonFire = new Setting(this, "First Person Fire").changeValue(true);
   private final Setting showPumpkinOverlay = new Setting(this, "Show Pumpkin Overlay").changeValue(true);

   public ForgePackTweaksMod() {
      super("Pack Tweaks");
      this.setDescription("Control the first-person fire and pumpkin overlays.");
      this.setCategories(ModCategory.HUD, ModCategory.MISC);
      this.setKeywords("Fire", "Pumpkin");
   }

   @SubscribeEvent
   public void onBlockOverlay(RenderBlockOverlayEvent event) {
      if (this.isEnabled() && event.player == this.mc.thePlayer && event.overlayType == OverlayType.FIRE
         && !this.firstPersonFire.getBooleanValue()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public void onHudOverlay(RenderGameOverlayEvent.Pre event) {
      if (!this.isEnabled() || event.type != RenderGameOverlayEvent.ElementType.HELMET
         || this.showPumpkinOverlay.getBooleanValue() || this.mc.thePlayer == null) {
         return;
      }
      ItemStack helmet = this.mc.thePlayer.inventory.armorItemInSlot(3);
      if (helmet != null && helmet.getItem() == Item.getItemFromBlock(Blocks.pumpkin)) {
         event.setCanceled(true);
      }
   }
}
