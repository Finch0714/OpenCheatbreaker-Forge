package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.event.IntEvent1;
import com.cheatbreaker.client.event.IntEvent4;
import com.cheatbreaker.client.event.WorldClientEvent;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import com.cheatbreaker.client.mod.setting.SettingsLevel;
import java.util.Calendar;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.ResourceLocation;

public class ForgeEnvironmentChangerMod extends AbstractMod {
   public final Setting timeSettings;
   public final Setting timeType;
   public final Setting worldTime;
   public final Setting timeMultiplierType;
   public final Setting timeMultiplierDelay;
   public final Setting timeMultiplierAmount;
   public final Setting adjustmentAmount;
   public final Setting increaseTimeKeybind;
   public final Setting decreaseTimeKeybind;
   public final Setting skySettings;
   public final Setting showHorizonLayer;
   public final Setting horizonYLevel;
   public final Setting weatherSettings;
   public final Setting allowThroughBlocks;
   public final Setting customWeather;
   public final Setting currentWeather;

   private boolean hasServerTime;
   private long lastServerTime;
   private long lastMultiplierUpdateMs;

   public ForgeEnvironmentChangerMod() {
      super("Environment Changer");
      this.setDescription("Allows you to change the environment around you to your liking.");
      this.setAuthors("Fyu (Time Changer)", "Sk1er (Snow)");
      this.setCategories(ModCategory.MISC);
      this.setIcon(new ResourceLocation("client/icons/mods/sun-moon.png"), 39, 40);

      this.timeSettings = new SettingGroup(this, "Time Settings").changeValue(true);
      this.timeType = new Setting(this, "Time Type")
         .changeValue("Server")
         .setStringValues("Server", "Real Time", "Static")
         .setOnUpdate(obj -> {
            if (this.isEnabled()) {
               if ("Server".equals(obj)) {
                  this.restoreServerTime();
               } else {
                  this.applyTime();
               }
            }
         })
         .withParents(this.timeSettings);
      this.worldTime = new Setting(this, "World Time")
         .changeValue(-14490)
         .setRange(-22880, -6100)
         .setShowValue(false)
         .setIconNames("moon-64", "sun-64")
         .setIconScales(7.5F, 10.0F)
         .setIconYOffsets(0.0F, -4.0F)
         .setCondition(() -> "Static".equals(this.timeType.getValue()))
         .withParents(this.timeSettings)
         .setOnUpdate(obj -> {
            if (this.mc.theWorld != null && this.isEnabled() && "Static".equals(this.timeType.getValue())) {
               this.mc.theWorld.setWorldTime(Integer.parseInt(obj.toString()));
            }
         });
      this.timeMultiplierType = new Setting(this, "Time Multiplier Type")
         .changeValue("Vanilla")
         .setStringValues("Vanilla", "Accelerate", "Decelerate")
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setCondition(() -> "Static".equals(this.timeType.getValue()))
         .withParents(this.timeSettings);
      this.timeMultiplierDelay = new Setting(this, "Time Multiplier Delay")
         .setUnit("ms")
         .changeValue(300)
         .setRange(300, 5000)
         .setCustomizationLevel(SettingsLevel.ADVANCED)
         .setCondition(() -> "Static".equals(this.timeType.getValue()))
         .withParents(this.timeSettings);
      this.timeMultiplierAmount = new Setting(this, "Time Multiplier Amount")
         .changeValue(0)
         .setRange(0, 10)
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setCondition(() -> "Static".equals(this.timeType.getValue()))
         .withParents(this.timeSettings);
      this.adjustmentAmount = new Setting(this, "Adjustment Amount")
         .changeValue(100)
         .setRange(1, 1000)
         .setCondition(() -> "Static".equalsIgnoreCase(this.timeType.getStringValue()))
         .withParents(this.timeSettings)
         .setCustomizationLevel(SettingsLevel.MEDIUM);
      this.increaseTimeKeybind = new Setting(this, "Increase Time Keybind")
         .changeValue(0)
         .setMouseBind(false)
         .setCondition(() -> "Static".equalsIgnoreCase(this.timeType.getStringValue()))
         .withParents(this.timeSettings)
         .setCustomizationLevel(SettingsLevel.MEDIUM);
      this.decreaseTimeKeybind = new Setting(this, "Decrease Time Keybind")
         .changeValue(0)
         .setMouseBind(false)
         .setCondition(() -> "Static".equalsIgnoreCase(this.timeType.getStringValue()))
         .withParents(this.timeSettings)
         .setCustomizationLevel(SettingsLevel.MEDIUM);

      this.skySettings = new SettingGroup(this, "Sky Settings").changeValue(true);
      this.showHorizonLayer = new Setting(this, "Show Horizon Layer")
         .changeValue("ON")
         .setStringValues("OFF", "ON")
         .withHierarchyParents(this.skySettings);
      this.horizonYLevel = new Setting(this, "Horizon Y Level")
         .changeValue(63.0)
         .setRange(0.0, 63.0)
         .withHierarchyParents(this.skySettings)
         .setCondition(() -> !"OFF".equals(this.showHorizonLayer.getValue()));

      this.weatherSettings = new SettingGroup(this, "Weather Settings").changeValue(true);
      this.allowThroughBlocks = new Setting(this, "Allow Through Blocks")
         .changeValue(false)
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .withHierarchyParents(this.weatherSettings);
      this.customWeather = new Setting(this, "Custom Weather")
         .changeValue(false)
         .withHierarchyParents(this.weatherSettings);
      this.currentWeather = new Setting(this, "Current Weather")
         .changeValue("Clear")
         .setStringValues("Clear", "Rain", "Snow")
         .withHierarchyParents(this.customWeather);

      this.addEventHandler(WorldClientEvent.class, this::onWorldChange);
      this.addEventHandler(IntEvent4.class, this::onKeyInput);
      this.addEventHandler(IntEvent1.class, this::onMouseInput);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.lastMultiplierUpdateMs = System.currentTimeMillis();
      this.applyTime();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.restoreServerTime();
   }

   public boolean isTimeOverridden() {
      return this.isEnabled() && !"Server".equals(this.timeType.getValue());
   }

   public void recordServerTime(long time) {
      this.lastServerTime = time;
      this.hasServerTime = true;
   }

   public void onTick() {
      if (!this.isEnabled() || this.mc.theWorld == null) {
         return;
      }
      String mode = this.timeType.getStringValue();
      if ("Real Time".equals(mode)) {
         this.mc.theWorld.setWorldTime(this.getRealWorldTime());
      } else if ("Static".equals(mode)) {
         String multiplierMode = this.timeMultiplierType.getStringValue();
         int amount = this.timeMultiplierAmount.getIntValue();
         if (!"Vanilla".equalsIgnoreCase(multiplierMode) && amount > 0) {
            long now = System.currentTimeMillis();
            if (now - this.lastMultiplierUpdateMs >= this.timeMultiplierDelay.getIntValue()) {
               this.lastMultiplierUpdateMs = now;
               long current = this.mc.theWorld.getWorldTime();
               if ("Accelerate".equalsIgnoreCase(multiplierMode)) {
                  this.mc.theWorld.setWorldTime(current + amount * 100L);
               } else if ("Decelerate".equalsIgnoreCase(multiplierMode)) {
                  this.mc.theWorld.setWorldTime(current - amount * 100L);
               }
            }
         } else {
            this.mc.theWorld.setWorldTime(this.worldTime.getIntValue());
         }
      }
   }

   public void applyTime() {
      if (this.mc.theWorld == null) {
         return;
      }
      if ("Real Time".equals(this.timeType.getValue())) {
         this.mc.theWorld.setWorldTime(this.getRealWorldTime());
      } else if ("Static".equals(this.timeType.getValue())) {
         this.mc.theWorld.setWorldTime(this.worldTime.getIntValue());
      }
   }

   public int getRealWorldTime() {
      Calendar now = Calendar.getInstance();
      int hour = now.get(Calendar.HOUR_OF_DAY) - 6;
      if (hour <= 0) {
         hour += 24;
      }
      int seconds = now.get(Calendar.SECOND) + now.get(Calendar.MINUTE) * 60;
      return (int)(hour * 1000 + seconds / 3.6);
   }

   public boolean isCustomWeatherActive() {
      return this.isEnabled() && this.customWeather.getBooleanValue();
   }

   public boolean isAllowThroughBlocks() {
      return this.isEnabled() && this.allowThroughBlocks.getBooleanValue();
   }

   public boolean isCustomRain() {
      return this.isCustomWeatherActive() && "Rain".equals(this.currentWeather.getStringValue());
   }

   public boolean isCustomSnow() {
      return this.isCustomWeatherActive() && "Snow".equals(this.currentWeather.getStringValue());
   }

   public boolean isCustomClear() {
      return this.isCustomWeatherActive() && "Clear".equals(this.currentWeather.getStringValue());
   }

   public double resolveHorizon(double vanillaHorizon) {
      if (!this.isEnabled()) {
         return vanillaHorizon;
      }
      if ("OFF".equals(this.showHorizonLayer.getValue())) {
         return Double.NEGATIVE_INFINITY;
      }
      return this.horizonYLevel.getDoubleValue();
   }

   private void restoreServerTime() {
      WorldClient world = this.mc.theWorld;
      if (world != null && this.hasServerTime) {
         world.setWorldTime(this.lastServerTime);
      }
   }

   private void onWorldChange(WorldClientEvent event) {
      this.hasServerTime = false;
      this.lastMultiplierUpdateMs = System.currentTimeMillis();
      this.applyTime();
   }

   private void onKeyInput(IntEvent4 event) {
      if (this.mc.currentScreen == null) {
         this.adjustTimeForBind(event.getIntValue(), false);
      }
   }

   private void onMouseInput(IntEvent1 event) {
      if (this.mc.currentScreen == null) {
         this.adjustTimeForBind(event.getEventButton(), true);
      }
   }

   private void adjustTimeForBind(int code, boolean mouse) {
      if (!"Static".equalsIgnoreCase(this.timeType.getStringValue()) || this.mc.theWorld == null) {
         return;
      }
      if (code != 0 || mouse) {
         if (this.matchesBind(this.increaseTimeKeybind, code, mouse)) {
            int next = Math.min(this.worldTime.getIntValue() + this.adjustmentAmount.getIntValue(), -6100);
            this.worldTime.changeValue(next);
         } else if (this.matchesBind(this.decreaseTimeKeybind, code, mouse)) {
            int next = Math.max(this.worldTime.getIntValue() - this.adjustmentAmount.getIntValue(), -22880);
            this.worldTime.changeValue(next);
         }
      }
   }

   private boolean matchesBind(Setting setting, int code, boolean mouse) {
      if (setting.hasMouseBind() != mouse) {
         return false;
      }
      int bound = setting.getIntValue();
      if (!mouse && bound == 0) {
         return false;
      }
      return bound == code;
   }
}
