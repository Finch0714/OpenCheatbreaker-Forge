package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.IntEvent1;
import com.cheatbreaker.client.event.IntEvent4;
import com.cheatbreaker.client.mod.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ForgeAutoTextMod extends AbstractMod {
   private static final int MAX_RECENT_USES = 5;
   private static final long RATE_LIMIT_WINDOW_MS = 2000L;

   public JsonObject autoTextOptions = new JsonObject();
   public String activeHotkey = "";
   public String[] allowedCommands = new String[]{
      "/skyblock", "/play", "/lobby", "/hub", "/spawn", "/main", "/leave", "/warp", "/rejoin"
   };
   public List<Long> recentUses = new ArrayList<>();
   public List<Setting> hotkeySettings = new ArrayList<>();
   public int nextHotkeyIndex = 1;

   public ForgeAutoTextMod() {
      super("Auto Text");
      this.setEnabledByDefault(false);
      this.setLabel("/command", 1.0F);
      this.setCategories(ModCategory.MISC);
      this.setShowLabelInList(false);
      this.addEventHandler(IntEvent4.class, this::onKeyPress);
      this.addEventHandler(IntEvent1.class, this::onMousePress);
   }

   public void addHotkey() {
      String name = "Hot key " + this.nextHotkeyIndex;
      Setting hotkey = new Setting(this, name).changeValue("/Command").enableKeyCode(0).setMouseBind(false);
      this.hotkeySettings.add(hotkey);
      this.nextHotkeyIndex++;

      boolean present = false;
      for (Setting existing : this.getSettings()) {
         if (existing == hotkey || existing.getName().equalsIgnoreCase(name)) {
            present = true;
            break;
         }
      }
      if (!present) {
         this.getSettings().add(hotkey);
      }

      if (CheatBreaker.getInstance().getConfigFileManager() != null) {
         CheatBreaker.getInstance().getConfigFileManager().saveAll();
      }
   }

   public void resetHotkeys(boolean ignoreCase) {
      this.getSettings().removeIf(setting -> ignoreCase
         ? setting.getName().toLowerCase().startsWith("hot key")
         : setting.getName().startsWith("Hot key"));
      this.hotkeySettings.clear();
      this.nextHotkeyIndex = 1;
      this.activeHotkey = "";
   }

   public String getActiveHotkey() {
      return this.activeHotkey;
   }

   public void setActiveHotkey(String name) {
      this.activeHotkey = name == null ? "" : name;
   }

   public boolean isAllowedCommand(String command) {
      if (command == null) {
         return false;
      }
      for (String prefix : this.allowedCommands) {
         if (command.startsWith(prefix)) {
            return true;
         }
      }
      return false;
   }

   public void sendCommand(String command) {
      if (this.mc.thePlayer == null || command == null || command.trim().isEmpty()) {
         return;
      }
      if (this.mc.isIntegratedServerRunning() || !this.isRestricted() || this.isAllowedCommand(command)) {
         this.mc.thePlayer.sendChatMessage(command);
      } else {
         this.mc.thePlayer.addChatMessage(
            new ChatComponentText(EnumChatFormatting.RED + "\"" + command + "\" is not allowed on this server.")
         );
      }
   }

   public void onKeyPress(IntEvent4 event) {
      if (this.mc.currentScreen != null || this.mc.thePlayer == null) {
         return;
      }
      int key = event.getIntValue();
      if (key == Keyboard.KEY_NONE) {
         return;
      }
      long now = System.currentTimeMillis();
      this.recentUses.removeIf(timestamp -> timestamp < now - RATE_LIMIT_WINDOW_MS);

      for (Setting setting : this.getSettings()) {
         if (setting.getName() != null
            && setting.hasKeycode()
            && !setting.hasMouseBind()
            && setting.getKeyCode() != Keyboard.KEY_NONE
            && setting.getKeyCode() == key
            && Keyboard.getKeyName(setting.getKeyCode()) != null
            && this.recentUses.size() < MAX_RECENT_USES) {
            this.sendCommand(setting.getStringValue());
            this.recentUses.add(now);
         }
      }
   }

   public void onMousePress(IntEvent1 event) {
      if (this.mc.currentScreen != null || this.mc.thePlayer == null) {
         return;
      }
      int button = event.getEventButton();
      if (button < 0) {
         return;
      }
      long now = System.currentTimeMillis();
      this.recentUses.removeIf(timestamp -> timestamp < now - RATE_LIMIT_WINDOW_MS);

      for (Setting setting : this.getSettings()) {
         if (setting.getName() != null
            && setting.hasKeycode()
            && setting.hasMouseBind()
            && setting.getKeyCode() != 0
            && setting.getKeyCode() == button
            && Mouse.getButtonName(setting.getKeyCode()) != null
            && Mouse.isButtonDown(setting.getKeyCode())
            && this.recentUses.size() < MAX_RECENT_USES) {
            this.sendCommand(setting.getStringValue());
            this.recentUses.add(now);
         }
      }
   }

   @Override
   public void renderPreview(int x, int y, int width, int height) {
      float stringWidth = Minecraft.getMinecraft().fontRendererObj.getStringWidth(this.getLabel());
      float drawX = x - 1 + width / 2.0F - stringWidth / 2.0F;
      Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(this.getLabel(), drawX, y + height / 2.0F - 43.0F, -1);
      Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(this.getLabel(), drawX, y + height / 2.0F - 34.0F, -1);
      Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(this.getLabel(), drawX, y + height / 2.0F - 25.0F, -1);
      Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(this.getLabel(), drawX, y + height / 2.0F - 16.0F, -1);
   }

   @Override
   public void beforeSave() {
      this.autoTextOptions = new JsonObject();
   }

   @Override
   public void saveCustomSetting(Setting setting) {
      if (setting != null && setting.getName() != null && setting.getName().startsWith("Hot key")) {
         JsonObject entry = new JsonObject();
         entry.addProperty("keycode", setting.getKeyCode());
         entry.addProperty("mouse", setting.hasMouseBind());
         entry.addProperty("command", setting.getStringValue());
         this.autoTextOptions.add(setting.getName(), entry);
      }
   }

   @Override
   public void saveCustomConfig(JsonObject jsonObject) {
      jsonObject.add("autoTextOptions", this.autoTextOptions);
   }

   @Override
   public boolean loadCustomConfig(JsonObject jsonObject) {
      if (jsonObject == null || !jsonObject.has("autoTextOptions") || !jsonObject.get("autoTextOptions").isJsonObject()) {
         return true;
      }

      JsonObject options = jsonObject.getAsJsonObject("autoTextOptions");
      for (int i = 1; i <= options.entrySet().size(); i++) {
         String name = "Hot key " + i;
         JsonElement element = options.get(name);
         if (element == null || !element.isJsonObject() || this.hasSetting(name)) {
            continue;
         }
         JsonObject entry = element.getAsJsonObject();
         int keyCode = entry.has("keycode") ? entry.get("keycode").getAsInt() : 0;
         boolean mouse = entry.has("mouse") && entry.get("mouse").getAsBoolean();
         String command = entry.has("command") ? entry.get("command").getAsString() : "/Command";

         Setting setting = new Setting(this.getSettings(), name);
         setting.enableKeyCode(keyCode);
         setting.setMouseBind(mouse);
         setting.changeValue(command);
         this.hotkeySettings.add(setting);
         this.nextHotkeyIndex = Math.max(this.nextHotkeyIndex, i + 1);
      }

      return true;
   }
}
