package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ForgeChatMod extends AbstractMod {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private final Setting timestamps = new Setting(this, "Timestamps").changeValue(false);
   private final Setting height = new Setting(this, "Chat Height Position").changeValue(0).setRange(-14, 32).setUnit("px");

   public ForgeChatMod() {
      super("Chat");
      this.setDescription("Add local timestamps and reposition the chat overlay while chat is closed.");
      this.setCategories(ModCategory.HUD, ModCategory.SERVER);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onChatReceived(ClientChatReceivedEvent event) {
      if (this.isEnabled() && this.timestamps.getBooleanValue() && event.type != 2 && event.message != null) {
         ChatComponentText prefix = new ChatComponentText("[" + LocalTime.now().format(TIME) + "] ");
         prefix.getChatStyle().setColor(EnumChatFormatting.GRAY);
         event.message = new ChatComponentText("").appendSibling(prefix).appendSibling(event.message);
      }
   }

   @SubscribeEvent
   public void onChatRender(RenderGameOverlayEvent.Chat event) {
      if (this.isEnabled() && !(this.mc.currentScreen instanceof GuiChat)) {
         event.posY -= this.height.getIntValue();
      }
   }
}
