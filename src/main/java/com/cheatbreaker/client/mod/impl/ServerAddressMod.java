package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.event.SimpleEvent26;
import com.cheatbreaker.client.event.WorldClientEvent;
import com.cheatbreaker.client.mod.AbstractIconHudMod;
import com.cheatbreaker.client.mod.ModCategory;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.ResourceLocation;

public class ServerAddressMod extends AbstractIconHudMod {
   public String text = "";

   public void run() {
      ResourceLocation icon = this.mc.getCurrentServerData() == null || this.mc.isSingleplayer()
         ? null : new ResourceLocation("servers/" + this.text + "/icon");
      if (icon == null || this.mc.getTextureManager().getTexture(icon) == null) {
         icon = new ResourceLocation("textures/misc/unknown_server.png");
      }
      this.setResourceLocation2(icon);
   }

   public void run2() {
      if (this.mc.isSingleplayer()) {
         this.text = "Singleplayer";
      } else {
         ServerData server = this.mc.getCurrentServerData();
         this.text = server == null ? "Unknown server" : server.serverIP;
      }
   }

   @Override
   public String getLabelText() {
      return "IP";
   }

   @Override
   public String getStaticText() {
      return this.text;
   }

   @Override
   public String getDynamicText() {
      return this.text;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.run3();
   }

   public void run3() {
      this.run2();
      this.run();
   }

   public ServerAddressMod() {
      super("Server Address");
      this.setDescription("Displays the address of the current connected server.");
      this.setCategories(ModCategory.HUD, ModCategory.SERVER);
      this.handleString("[minehq.com]");
      this.addEventHandler(SimpleEvent26.class, simpleEvent26 -> this.run3());
      this.addEventHandler(WorldClientEvent.class, worldClientEvent -> this.run3());
   }
}
