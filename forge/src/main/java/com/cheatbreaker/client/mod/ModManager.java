package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.impl.ArmorStatusMod;
import com.cheatbreaker.client.mod.impl.BlockOverlayMod;
import com.cheatbreaker.client.mod.impl.BossBarMod;
import com.cheatbreaker.client.mod.impl.CPSMod;
import com.cheatbreaker.client.mod.impl.ClockMod;
import com.cheatbreaker.client.mod.impl.CooldownsMod;
import com.cheatbreaker.client.mod.impl.CoordinatesMod;
import com.cheatbreaker.client.mod.impl.CrosshairMod;
import com.cheatbreaker.client.mod.impl.DateMod;
import com.cheatbreaker.client.mod.impl.DemoTimerMod;
import com.cheatbreaker.client.mod.impl.DirectionHUDMod;
import com.cheatbreaker.client.mod.impl.FOVChangerMod;
import com.cheatbreaker.client.mod.impl.FPSMod;
import com.cheatbreaker.client.mod.impl.HitColorMod;
import com.cheatbreaker.client.mod.impl.HitboxesMod;
import com.cheatbreaker.client.mod.impl.HurtCamMod;
import com.cheatbreaker.client.mod.impl.KeyStrokesMod;
import com.cheatbreaker.client.mod.impl.MemoryUsageMod;
import com.cheatbreaker.client.mod.impl.PackDisplayMod;
import com.cheatbreaker.client.mod.impl.ParticlesMod;
import com.cheatbreaker.client.mod.impl.PlaytimeMod;
import com.cheatbreaker.client.mod.impl.PotionCounterMod;
import com.cheatbreaker.client.mod.impl.PotionEffectsMod;
import com.cheatbreaker.client.mod.impl.ReachDisplayMod;
import com.cheatbreaker.client.mod.impl.SaturationMod;
import com.cheatbreaker.client.mod.impl.ScoreboardMod;
import com.cheatbreaker.client.mod.impl.ServerAddressMod;
import com.cheatbreaker.client.mod.impl.TNTTimerMod;
import com.cheatbreaker.client.mod.impl.TitlesMod;
import com.cheatbreaker.client.mod.impl.WindowSizeMod;
import com.cheatbreaker.client.mod.impl.ZansMinimapMod;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingType;
import com.cheatbreaker.client.ui.component.KeybindComponent;
import com.cheatbreaker.forge.ForgeCombatEvents;
import com.cheatbreaker.forge.ForgeHudEvents;
import com.cheatbreaker.forge.ForgeUtilityEvents;
import com.cheatbreaker.forge.ForgeVisualEvents;
import com.cheatbreaker.forge.ForgeWorldEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

public final class ModManager {
   public final List<AbstractMod> abstractModList = new ArrayList<>();
   public final List<AbstractNamedMod> abstractNamedModList = new ArrayList<>();
   public final List<AbstractInternalMod> abstractInternalModList = new ArrayList<>();
   public final Map<Setting, KeybindComponent> settingToKeybindComponentMap = new HashMap<>();
   public final ArmorStatusMod armorStatusMod;
   public final BossBarMod bossBarMod;
   public final CPSMod cpsmod;
   public final KeyStrokesMod keyStrokesMod;
   public final PotionEffectsMod potionEffectsMod;
   public final SaturationMod saturationMod;
   public final ScoreboardMod scoreboardMod;
   public final TitlesMod titlesMod;
   public final CrosshairMod crosshairMod;
   public final DemoTimerMod demoTimerMod;
   public final ForgePlayerListMod playerListMod;
   public final ForgePerspectiveMod perspectiveMod;
   public final HitColorMod hitColorMod;
   public final HurtCamMod hurtCamMod;
   public final ParticlesMod particlesMod;
   public final HitboxesMod hitboxesMod;
   public final CooldownsMod cooldownsMod;
   public final ForgeHypixelCollectionMod hypixelCollectionMod;
   public final ForgeNickHiderMod nickHiderMod;
   public final ForgeAutoTextMod autoTextMod;
   public int intValue2;
   public String text;

   public ModManager() {
      this.abstractModList.add(this.armorStatusMod = new ArmorStatusMod());
      this.abstractModList.add(this.bossBarMod = new BossBarMod());
      this.abstractModList.add(new ClockMod());
      this.abstractModList.add(this.cpsmod = new CPSMod());
      this.abstractModList.add(new MemoryUsageMod());
      this.abstractModList.add(new CoordinatesMod());
      this.abstractModList.add(new DateMod());
      this.abstractModList.add(new DirectionHUDMod());
      this.abstractModList.add(new FPSMod());
      this.abstractModList.add(this.keyStrokesMod = new KeyStrokesMod());
      this.abstractModList.add(new PackDisplayMod());
      this.abstractModList.add(new ForgePingMod());
      this.abstractModList.add(new PlaytimeMod());
      this.abstractModList.add(new PotionCounterMod());
      this.potionEffectsMod = new PotionEffectsMod();
      this.potionEffectsMod.showPotionInfoInInventory.setCondition(() -> false);
      this.abstractModList.add(this.potionEffectsMod);
      this.abstractModList.add(this.saturationMod = new ForgeSaturationMod());
      this.abstractModList.add(new ServerAddressMod());
      this.abstractModList.add(this.scoreboardMod = new ScoreboardMod());
      this.abstractModList.add(this.titlesMod = new TitlesMod());
      this.titlesMod.setHudOnly(true);
      this.titlesMod.setRenderHudAndDefault(true);
      this.titlesMod.setEnabledByDefault(false);
      this.abstractModList.add(this.crosshairMod = new CrosshairMod());
      this.crosshairMod.crosshairPreview.setCondition(() -> false);
      this.crosshairMod.previewBackground.setCondition(() -> false);
      this.abstractModList.add(this.playerListMod = new ForgePlayerListMod());
      this.abstractModList.add(new ReachDisplayMod());
      BlockOverlayMod blockOverlay = new BlockOverlayMod();
      blockOverlay.setEnabledByDefault(false);
      blockOverlay.renderWithoutDepth.setCondition(() -> false);
      this.abstractModList.add(blockOverlay);
      FOVChangerMod fov = new FOVChangerMod();
      this.abstractModList.add(fov);
      TNTTimerMod tntTimer = new TNTTimerMod();
      tntTimer.adjustForBedwarsAndSkywars.changeValue("Never").setStringValues("Never").setCondition(() -> false);
      this.abstractModList.add(tntTimer);
      this.registerForgeMod(new ForgeChatMod());
      this.registerForgeMod(new ForgePackTweaksMod());
      this.registerForgeMod(new ForgeViewBobbingMod());
      this.registerForgeMod(new ForgeToggleSprintMod());
      this.registerForgeMod(new ForgeSpsMod());
      this.registerForgeMod(new ForgeAnimationsMod());
      this.abstractModList.add(new ZansMinimapMod());
      this.abstractModList.add(this.perspectiveMod = new ForgePerspectiveMod());
      this.abstractModList.add(this.hitColorMod = new HitColorMod());
      this.abstractModList.add(this.hurtCamMod = new HurtCamMod());
      this.abstractModList.add(this.particlesMod = new ParticlesMod());
      this.abstractModList.add(this.hitboxesMod = new HitboxesMod());
      this.abstractModList.add(this.cooldownsMod = new CooldownsMod());
      ForgeEnvironmentChangerMod environmentChanger = new ForgeEnvironmentChangerMod();
      ForgeEnchantmentGlintMod enchantmentGlint = new ForgeEnchantmentGlintMod();
      ForgeNametagMod nametag = new ForgeNametagMod();
      ForgeItemPhysicsMod itemPhysics = new ForgeItemPhysicsMod();
      ForgeFullbrightMod fullbright = new ForgeFullbrightMod();
      ForgeZoomMod zoom = new ForgeZoomMod();
      this.abstractModList.add(environmentChanger);
      this.abstractModList.add(enchantmentGlint);
      this.abstractModList.add(nametag);
      this.abstractModList.add(itemPhysics);
      this.abstractModList.add(fullbright);
      this.abstractModList.add(zoom);
      this.abstractModList.add(this.hypixelCollectionMod = new ForgeHypixelCollectionMod());
      this.abstractModList.add(this.nickHiderMod = new ForgeNickHiderMod());
      this.abstractModList.add(this.autoTextMod = new ForgeAutoTextMod());
      this.demoTimerMod = Minecraft.getMinecraft().isDemo() ? new DemoTimerMod() : null;
      if (this.demoTimerMod != null) {
         this.abstractModList.add(this.demoTimerMod);
      }
      this.registerCustomMods();
      MinecraftForge.EVENT_BUS.register(new ForgeHudEvents(this));
      MinecraftForge.EVENT_BUS.register(new ForgeWorldEvents(blockOverlay, fov, tntTimer));
      MinecraftForge.EVENT_BUS.register(new ForgeCombatEvents(
         this.perspectiveMod, this.hitColorMod, this.hurtCamMod, this.particlesMod, this.hitboxesMod, this.cooldownsMod));
      MinecraftForge.EVENT_BUS.register(new ForgeVisualEvents(
         environmentChanger, enchantmentGlint, nametag, itemPhysics, fullbright, zoom));
      MinecraftForge.EVENT_BUS.register(new ForgeUtilityEvents(
         this.hypixelCollectionMod, this.nickHiderMod, this.autoTextMod));
   }

   public boolean isCrosshairTeammate(EntityPlayer player) {
      Minecraft mc = Minecraft.getMinecraft();
      return mc.thePlayer != null && mc.thePlayer.isOnSameTeam(player);
   }

   private void registerForgeMod(AbstractMod mod) {
      this.abstractModList.add(mod);
      MinecraftForge.EVENT_BUS.register(mod);
   }

   private void registerCustomMods() {
      this.abstractModList.add(new WindowSizeMod());
   }

   public AbstractMod findAbstractMod(String name) {
      return this.abstractModList.stream().filter(mod -> mod.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
   }

   public boolean check() {
      return false;
   }

   public void setText(String name) {
      this.text = name;
   }

   public void setIntValue2(int scrollOffset) {
      this.intValue2 = scrollOffset;
   }

   public boolean checkSetting(Setting setting, int key) {
      return this.checkSetting(setting, key, false, false, false);
   }

   public boolean checkSetting(Setting setting, int key, boolean shift, boolean ctrl, boolean alt) {
      return this.settingToKeybindComponentMap.keySet().stream().anyMatch(other ->
         other != setting && other.getType() == SettingType.INTEGER && (
            other.hasKeycode() && key == other.getKeyCode()
               || key == other.getIntValue()
                  && shift == other.isRequireShift() && ctrl == other.isRequireCtrl() && alt == other.isRequireAlt()));
   }
}
