package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.event.IntEvent6;
import com.cheatbreaker.client.mod.impl.SPSMod;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ForgeSpsMod extends SPSMod {
   private EntityPlayerSP player;

   public ForgeSpsMod() {
      this.counter.setStringValues("Swing").changeValue("Swing").setCondition(() -> false);
      this.setDescription("Counts local arm-swing animations per second, sampled each client tick.");
      this.run();
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END || !this.isEnabled()) {
         return;
      }
      EntityPlayerSP current = this.mc.thePlayer;
      if (this.player != current) {
         this.player = current;
         this.clearSamples();
      }
      if (current != null && this.mc.currentScreen == null && !this.mc.isGamePaused()
         && current.isSwingInProgress && current.swingProgressInt == 0) {
         this.onIntEvent6(new IntEvent6(0));
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onAttack(AttackEntityEvent event) {
      if (this.isEnabled() && event.entityPlayer == this.mc.thePlayer) {
         this.longValue = System.currentTimeMillis();
      }
   }

   @Override
   public void onDisable() {
      this.clearSamples();
      super.onDisable();
   }

   private void clearSamples() {
      this.longValue = 0;
      this.longValueQueue.clear();
      this.longValueQueue2.clear();
   }
}
