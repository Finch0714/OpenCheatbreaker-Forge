package com.cheatbreaker.client;

import com.cheatbreaker.client.config.ConfigFileManager;
import com.cheatbreaker.client.config.ConfigManager;
import com.cheatbreaker.client.config.Profile;
import com.cheatbreaker.client.event.EventBus;
import com.cheatbreaker.client.font.FontManager;
import com.cheatbreaker.client.manager.UiManager;
import com.cheatbreaker.client.mod.AbstractMod;
import com.cheatbreaker.client.mod.KeybindSettings;
import com.cheatbreaker.client.mod.ModManager;
import com.cheatbreaker.client.mod.impl.DirectionHUDMod;
import com.cheatbreaker.client.mod.impl.FPSMod;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.theme.Theme;
import com.cheatbreaker.client.ui.component.SettingComponent;
import com.cheatbreaker.client.ui.screen.ModsScreen;
import com.cheatbreaker.forge.ForgeVisualEvents;
import com.cheatbreaker.forge.MenuBlur;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.FrameTimer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Client services used by the shared screen and HUD modules in the Forge source set. */
public final class CheatBreaker {
   public static final String clientName = "CheatBreaker";
   private static final Pattern COLOR_CODE = Pattern.compile("(?i)\u00a7[0-9A-FR]");
   private static final CheatBreaker INSTANCE = new CheatBreaker();

   public final List<Profile> profiles = new ArrayList<>();
   public Map<String, Theme> themes = new HashMap<>();
   public ConfigManager configManager;
   public ConfigFileManager configFileManager;
   private final long startTime = System.currentTimeMillis();
   private Field viewFrustumField;
   private final EventBus eventBus = new EventBus();
   private final MenuBlur menuBlur = new MenuBlur();
   private final List<UUID> mutedPlayers = new ArrayList<>();
   private FontManager fontManager;
   private KeybindSettings keybindSettings;
   private ModManager modManager;
   private UiManager uiManager;

   private CheatBreaker() {
   }

   public static CheatBreaker getInstance() {
      return INSTANCE;
   }

   public void init() {
      this.configManager = new ConfigManager();
      this.keybindSettings = new KeybindSettings();
      this.fontManager = new FontManager();
      this.fontManager.run();
      this.uiManager = new UiManager();
      this.modManager = new ModManager();
      this.configManager.run();
      this.configFileManager.loadAll();
      MinecraftForge.EVENT_BUS.register(this.menuBlur);
   }

   public Minecraft getMc() { return Minecraft.getMinecraft(); }
   public void renderCompassMarkers(DirectionHUDMod compass, EntityPlayer player, float x, float y, float yaw) {
      ForgeVisualEvents.renderCompassMarkers(compass, player, x, y, yaw);
   }
   public int getDurabilityColor(int value) { return -1; }
   public long getStartTime() { return this.startTime; }

   public int getMinimumFps() {
      // Stable 20 leaves these FrameTimer methods under their SRG names.
      FrameTimer timer = this.getMc().func_181539_aj();
      return FPSMod.calculateMinimumFps(
         Minecraft.getDebugFPS(), timer.func_181746_c(), timer.func_181750_b(), timer.func_181749_a());
   }

   public ViewFrustum getViewFrustum() {
      RenderGlobal renderer = this.getMc().renderGlobal;
      if (renderer == null) {
         return null;
      }
      if (this.viewFrustumField == null) {
         this.viewFrustumField = ReflectionHelper.findField(RenderGlobal.class, "viewFrustum", "field_175008_n");
      }
      try {
         return (ViewFrustum)this.viewFrustumField.get(renderer);
      } catch (IllegalAccessException e) {
         throw new IllegalStateException("Could not read the render frustum", e);
      }
   }

   public EventBus getEventBus() { return this.eventBus; }
   public ConfigManager getConfigManager() { return this.configManager; }
   public ConfigFileManager getConfigFileManager() { return this.configFileManager; }
   public FontManager getFontManager() { return this.fontManager; }
   public KeybindSettings getKeybindSettings() { return this.keybindSettings; }
   public ModManager getModManager() { return this.modManager; }
   public UiManager getUiManager() { return this.uiManager; }
   public Map<String, Theme> getThemes() { return this.themes; }
   public void setThemes(Map<String, Theme> themes) { this.themes = themes; }
   public List<Profile> getProfiles() { return this.profiles; }
   public String getBranch() { return "forge"; }
   public List<ResourceLocation> getDefaultResources() { return Collections.emptyList(); }
   public List<UUID> getAutoMutedPlayers() { return this.mutedPlayers; }

   public float getGuiDrawDepth() {
      return 0.0F;
   }

   public void initModsScreen(ModsScreen screen) {
   }

   public void drawModsScreen(GuiScreen screen) {
   }

   public void closeModsScreen() {
      this.menuBlur.close();
      this.configFileManager.saveAll();
   }

   public Logger getLogger() { return LogManager.getLogger("OpenCheatBreaker"); }
   public int getChatColor(int index) {
      return this.getMc().fontRendererObj.getColorCode("0123456789abcdef".charAt(index));
   }

   public void addBlockListSettings(List<SettingComponent> components, AbstractMod mod, float scale) { }
   public void addCrosshairPreview(List<SettingComponent> components, float scale) { }
   public List<Setting> getAutoTextHotkeySettings() {
      return this.modManager.autoTextMod.hotkeySettings;
   }

   public void setActiveAutoTextHotkey(String name) {
      this.modManager.autoTextMod.setActiveHotkey(name);
   }

   public void notifySettingsChanged(String message) {
      this.configFileManager.saveAll();
   }

   public boolean isCustomNameSetting(Setting setting) {
      return setting == this.modManager.nickHiderMod.customNameString;
   }
   public boolean hasCosmeticsScreen() { return false; }
   public void openCosmeticsScreen() { }
   public boolean isNotificationsMod(Object mod) { return false; }
   public boolean isProfileKeyBinding(KeyBinding binding) { return false; }
   public void setKeyBindingModifiers(KeyBinding binding, boolean shift, boolean ctrl, boolean alt) { }

   public InputStream openDefaultResource(ResourceLocation resource) {
      return CheatBreaker.class.getResourceAsStream("/assets/" + resource.getResourceDomain() + "/" + resource.getResourcePath());
   }

   public String lastColorCode(String text) {
      Matcher matcher = COLOR_CODE.matcher(text);
      String code = "";
      while (matcher.find()) {
         code = matcher.group();
      }
      return code;
   }

   public boolean isFriendsScreenOpen() { return false; }
   public boolean isEditingAutoTextHotkey() {
      return !this.modManager.autoTextMod.getActiveHotkey().isEmpty();
   }

   public boolean isAutoTextMod(AbstractMod mod) {
      return mod == this.modManager.autoTextMod;
   }

   public void resetAutoTextHotkeys(boolean ignoreCase) {
      this.modManager.autoTextMod.resetHotkeys(ignoreCase);
   }

   public void addAutoTextHotkey() {
      this.modManager.autoTextMod.addHotkey();
   }
   public AbstractMod getBlockListMod() { return null; }
   public List<Integer> getConfigurableBlocks() { return Collections.emptyList(); }
   public void loadFavoriteStations(String names) { }
   public String saveFavoriteStations() { return ""; }
   public boolean requiresWorldRendererReload(Setting setting) { return false; }
   public boolean isFlyBoostSetting(Setting setting) { return false; }
   public void tickLegacyStream() { }
   public boolean migrateStandaloneConfig() { return false; }
}
