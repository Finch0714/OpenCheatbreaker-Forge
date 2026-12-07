package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.ClientTickEvent;
import com.cheatbreaker.client.event.IntEvent1;
import com.cheatbreaker.client.event.IntEvent4;
import com.cheatbreaker.client.event.IResourcePackEvent;
import com.cheatbreaker.client.event.ScaledResolutionEvent3;
import com.cheatbreaker.client.event.ScaledResolutionEvent7;
import com.cheatbreaker.client.event.SimpleEvent17;
import com.cheatbreaker.client.event.SimpleEvent26;
import com.cheatbreaker.client.event.WorldClientEvent;
import com.cheatbreaker.client.minimap.ForgeMinimapServerRules;
import com.cheatbreaker.client.mod.ModManager;
import com.cheatbreaker.client.ui.screen.ModSettingsScreen;
import com.cheatbreaker.client.ui.screen.ModsScreen;
import com.cheatbreaker.client.ui.screen.ProfileNameScreen;
import com.cheatbreaker.client.util.PackNameUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@Mod(modid = OpenCheatBreakerForge.MOD_ID, name = "OpenCheatBreaker Forge", version = "1.8.9",
   acceptedMinecraftVersions = "[1.8.9]", acceptableRemoteVersions = "*", clientSideOnly = true)
public final class OpenCheatBreakerForge {
   public static final String MOD_ID = "opencheatbreaker";

   private CheatBreaker client;
   private WorldClient world;

   @Mod.EventHandler
   public void init(FMLInitializationEvent event) {
      ForgeMinimapServerRules.register();
      MinecraftForge.EVENT_BUS.register(this);
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }

      Minecraft mc = Minecraft.getMinecraft();
      if (this.client == null) {
         CheatBreaker client = CheatBreaker.getInstance();
         client.init();
         this.client = client;
         ((IReloadableResourceManager)mc.getResourceManager()).registerReloadListener(resources ->
            client.getEventBus().handleEvent(new IResourcePackEvent(PackNameUtils.getTopResourcePack())));
      }

      if (this.world != mc.theWorld) {
         this.world = mc.theWorld;
         if (this.world != null) {
            this.client.getEventBus().handleEvent(new WorldClientEvent(this.world));
         }
         this.client.getEventBus().handleEvent(new SimpleEvent26());
      }

      ModManager mods = this.client.getModManager();
      if (mods.potionEffectsMod.isEnabled()) {
         mods.potionEffectsMod.refreshEffects();
      }
      this.client.getEventBus().handleEvent(new ClientTickEvent());

      while (this.client.getKeybindSettings().consumeOpenModsPress()) {
         if (mc.thePlayer != null && mc.currentScreen == null) {
            mc.displayGuiScreen(new ModsScreen());
         }
      }
   }

   @SubscribeEvent
   public void onKeyInput(InputEvent.KeyInputEvent event) {
      int key = Keyboard.getEventKey();
      if (this.client != null && key != Keyboard.KEY_NONE && Keyboard.getEventKeyState()) {
         this.client.getEventBus().handleEvent(new IntEvent4(key));
      }
   }

   @SubscribeEvent
   public void onMouseInput(InputEvent.MouseInputEvent event) {
      if (Minecraft.getMinecraft().currentScreen == null) {
         this.postMousePress();
      }
   }

   @SubscribeEvent
   public void onGuiMouseInput(GuiScreenEvent.MouseInputEvent.Post event) {
      if (event.gui instanceof GuiContainer) {
         this.postMousePress();
      }
      this.refreshControls(event.gui);
   }

   @SubscribeEvent
   public void onGuiKeyboardInput(GuiScreenEvent.KeyboardInputEvent.Post event) {
      this.refreshControls(event.gui);
   }

   private void refreshControls(GuiScreen screen) {
      if (this.client != null && screen instanceof GuiControls) {
         this.client.getEventBus().handleEvent(new SimpleEvent17());
      }
   }

   private void postMousePress() {
      int button = Mouse.getEventButton();
      if (this.client != null && button >= 0 && Mouse.getEventButtonState()) {
         this.client.getEventBus().handleEvent(new IntEvent1(button));
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onAttack(AttackEntityEvent event) {
      if (this.client != null && event.entityPlayer == Minecraft.getMinecraft().thePlayer
         && this.client.getModManager().cpsmod.isEnabled()) {
         this.client.getModManager().cpsmod.recordAttack();
      }
   }

   @SubscribeEvent
   public void onRenderBossHealth(RenderGameOverlayEvent.Pre event) {
      if (this.client != null && event.type == RenderGameOverlayEvent.ElementType.BOSSHEALTH
         && this.client.getModManager().bossBarMod.isEnabled()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public void onRenderHud(RenderGameOverlayEvent.Post event) {
      Minecraft mc = Minecraft.getMinecraft();
      if (this.client == null || mc.thePlayer == null || mc.gameSettings.hideGUI) {
         return;
      }
      if (event.type == RenderGameOverlayEvent.ElementType.FOOD && this.client.getModManager().saturationMod.isEnabled()) {
         this.client.getModManager().saturationMod.renderFoodOverlay(event.resolution, GuiIngameForge.right_height - 10);
      }
      if (event.type == RenderGameOverlayEvent.ElementType.ALL) {
         GuiScreen screen = mc.currentScreen;
         if (screen instanceof ModsScreen || screen instanceof ModSettingsScreen || screen instanceof ProfileNameScreen) {
            this.client.getEventBus().handleEvent(new ScaledResolutionEvent7(event.resolution));
         }
         this.client.getEventBus().handleEvent(new ScaledResolutionEvent3(event.resolution));
      }
   }
}
