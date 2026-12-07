package com.cheatbreaker.client.minimap;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientCustomPacketEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent.CustomPacketRegistrationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;

public final class ForgeMinimapServerRules {
   private static final String CHANNEL = "cheatbreaker:pm";
   private static final int SERVER_RULE_PACKET = 14;
   private static final int LEGACY_BUFFER_CAPACITY = 256;
   private NetworkManager announcedConnection;

   private ForgeMinimapServerRules() { }

   public static void register() {
      ForgeMinimapServerRules rules = new ForgeMinimapServerRules();
      NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL).register(rules);
      MinecraftForge.EVENT_BUS.register(rules);
   }

   @SubscribeEvent
   public void onChannelRegistration(CustomPacketRegistrationEvent<?> event) {
      if (event.side != Side.CLIENT || !event.registrations.contains(CHANNEL) || event.manager.isLocalChannel()) {
         return;
      }
      NetworkManager source = event.manager;
      boolean registering = "REGISTER".equals(event.operation);
      Minecraft.getMinecraft().addScheduledTask(() -> {
         // A server or proxy can announce the channel again after a backend change.
         MinimapPlatform.applyServerRule(source, "FORCED_OFF");
         if (registering && source != this.announcedConnection && source.isChannelOpen()) {
            this.announcedConnection = source;
            byte[] name = CHANNEL.getBytes(StandardCharsets.UTF_8);
            source.sendPacket(new C17PacketCustomPayload("REGISTER", new PacketBuffer(Unpooled.wrappedBuffer(name))));
         } else if (!registering && source == this.announcedConnection) {
            this.announcedConnection = null;
         }
      });
   }

   @SubscribeEvent
   public void onServerPacket(ClientCustomPacketEvent event) {
      String status = readMinimapStatus(event.packet.payload());
      if (status != null) {
         NetworkManager source = event.manager;
         Minecraft.getMinecraft().addScheduledTask(() -> MinimapPlatform.applyServerRule(source, status));
      }
   }

   static String readMinimapStatus(ByteBuf payload) {
      PacketBuffer packet = new PacketBuffer(payload.duplicate());
      try {
         if (packet.readVarIntFromBuffer() != SERVER_RULE_PACKET
            || !"minimapStatus".equals(packet.readStringFromBuffer(32))) {
            return null;
         }
         // The legacy rule packet carries boolean, integer and float fields before the string value.
         packet.skipBytes(1 + Integer.BYTES + Float.BYTES);
         String status = packet.readStringFromBuffer(32);
         if (!packet.isReadable()) {
            return status;
         }
         // The original encoder sent the backing array of a 256-byte Netty buffer.
         if (payload.readableBytes() != LEGACY_BUFFER_CAPACITY) {
            return null;
         }
         while (packet.isReadable()) {
            if (packet.readByte() != 0) {
               return null;
            }
         }
         return status;
      } catch (RuntimeException malformed) {
         return null;
      }
   }
}
