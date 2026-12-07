package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.impl.PingMod;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;

/** Uses the latency reported for the connected player in the vanilla player list. */
final class ForgePingMod extends PingMod {
   private NetHandlerPlayClient connection;
   private long lastSample;

   @Override
   public void handleServerData(ServerData serverData) {
      this.connection = null;
      this.longValue = -1L;
   }

   @Override
   public Number getNumericValue() {
      NetHandlerPlayClient handler = this.mc.getNetHandler();
      if (handler == null || this.mc.thePlayer == null || this.mc.isIntegratedServerRunning()) {
         this.handleServerData(null);
         return this.longValue;
      }

      long now = System.nanoTime();
      if (handler != this.connection) {
         this.connection = handler;
         this.longValue = -1L;
      } else if (this.longValue >= 0L && now - this.lastSample < TimeUnit.SECONDS.toNanos(this.refreshTime.getIntValue())) {
         return this.longValue;
      }

      NetworkPlayerInfo player = handler.getPlayerInfo(this.mc.thePlayer.getUniqueID());
      this.longValue = player == null ? -1L : player.getResponseTime();
      this.lastSample = now;
      return this.longValue;
   }

   @Override
   public String getDynamicText() {
      return this.getNumericValue().longValue() < 0L ? null : super.getDynamicText();
   }
}
