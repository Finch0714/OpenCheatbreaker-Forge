package com.cheatbreaker.forge;

import com.cheatbreaker.client.mod.ForgeAutoTextMod;
import com.cheatbreaker.client.mod.ForgeHypixelCollectionMod;
import com.cheatbreaker.client.mod.ForgeNickHiderMod;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ForgeUtilityEvents {
   private final ForgeHypixelCollectionMod hypixelMod;
   private final ForgeNickHiderMod nickHiderMod;
   private final ForgeAutoTextMod autoTextMod;

   public ForgeUtilityEvents(
      ForgeHypixelCollectionMod hypixelMod,
      ForgeNickHiderMod nickHiderMod,
      ForgeAutoTextMod autoTextMod
   ) {
      this.hypixelMod = hypixelMod;
      this.nickHiderMod = nickHiderMod;
      this.autoTextMod = autoTextMod;
   }

   @SubscribeEvent(priority = EventPriority.HIGH)
   public void onClientChatReceived(ClientChatReceivedEvent event) {
      if (this.hypixelMod != null) {
         this.hypixelMod.onChatReceived(event);
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onClientChatFallback(ClientChatReceivedEvent event) {
      // Only rewrite incoming chat messages if the FontRenderer bytecode transformer is not active.
      if (UtilityTransformer.isFontRendererPatched() || event.message == null || this.nickHiderMod == null) {
         return;
      }
      if (!this.nickHiderMod.shouldReplaceText()) {
         return;
      }
      String formatted = event.message.getFormattedText();
      String replaced = this.nickHiderMod.formatText(formatted);
      if (replaced != null && !replaced.equals(formatted)) {
         event.message = new ChatComponentText(replaced);
      }
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      if (this.hypixelMod != null) {
         this.hypixelMod.onClientTick();
      }
      if (this.nickHiderMod != null) {
         this.nickHiderMod.onClientTick();
      }
   }

   @SubscribeEvent
   public void onRenderLivingSpecials(RenderLivingEvent.Specials.Post<EntityLivingBase> event) {
      if (this.hypixelMod != null) {
         this.hypixelMod.onRenderPlayerSpecials(event);
      }
   }

   public ForgeHypixelCollectionMod getHypixelMod() {
      return this.hypixelMod;
   }

   public ForgeNickHiderMod getNickHiderMod() {
      return this.nickHiderMod;
   }

   public ForgeAutoTextMod getAutoTextMod() {
      return this.autoTextMod;
   }
}
