package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class ForgeToggleSprintMod extends AbstractBackgroundHudMod {
   private final Setting toggleSprint = new Setting(this, "Toggle Sprint").changeValue(true);
   private final Setting toggleSneak = new Setting(this, "Toggle Sneak").changeValue(false);
   private EntityPlayerSP player;
   private ToggleMovementInput input;
   private KeyBinding syntheticSprint;
   private int syntheticSprintCode;

   public ForgeToggleSprintMod() {
      super("Toggle Sprint");
      this.setDescription("Use the vanilla sprint or sneak key as a toggle and show your current movement state.");
      this.setCategories(ModCategory.HUD, ModCategory.MISC);
      this.handleString("Sprinting (Toggled)");
   }

   @Override
   public String getDefaultFormat() {
      return "%VALUE%";
   }

   @Override
   public String getLabelText() {
      return "Movement";
   }

   @Override
   public String getDynamicText() {
      if (this.player == null || this.input == null) {
         return null;
      }
      if (this.player.isSneaking()) {
         return this.input.sneakLatched ? "Sneaking (Toggled)" : "Sneaking";
      }
      if (this.player.isSprinting()) {
         return this.input.sprintLatched ? "Sprinting (Toggled)" : "Sprinting";
      }
      return this.input.sprintLatched ? "Sprint (Toggled)" : null;
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      this.restoreSprintKey();
      EntityPlayerSP current = this.mc.thePlayer;
      if (!this.isEnabled() || this.player != current || this.input != null && current.movementInput != this.input) {
         this.detachInput();
      }
      if (this.isEnabled() && this.input == null && current != null && current.movementInput != null
         && current.movementInput.getClass() == MovementInputFromOptions.class) {
         this.player = current;
         this.input = new ToggleMovementInput(current.movementInput);
         current.movementInput = this.input;
      }
   }

   @Override
   public void onDisable() {
      this.restoreSprintKey();
      this.detachInput();
      super.onDisable();
   }

   private void detachInput() {
      if (this.player != null && this.player.movementInput == this.input) {
         this.player.movementInput = this.input.original;
      }
      this.player = null;
      this.input = null;
   }

   private void restoreSprintKey() {
      if (this.syntheticSprint != null) {
         boolean physicalState = this.syntheticSprint.getKeyCode() == this.syntheticSprintCode
            && this.mc.currentScreen == null && this.mc.inGameHasFocus && GameSettings.isKeyDown(this.syntheticSprint);
         KeyBinding.setKeyBindState(this.syntheticSprintCode, physicalState);
         this.syntheticSprint = null;
      }
   }

   private void holdSprint(KeyBinding sprint) {
      int code = sprint.getKeyCode();
      if (sprint.isKeyDown() || code == 0) {
         return;
      }
      for (KeyBinding binding : this.mc.gameSettings.keyBindings) {
         if (binding != sprint && binding.getKeyCode() == code) {
            return;
         }
      }
      KeyBinding.setKeyBindState(code, true);
      this.syntheticSprint = sprint;
      this.syntheticSprintCode = code;
   }

   private final class ToggleMovementInput extends MovementInput {
      private final MovementInput original;
      private boolean sprintLatched;
      private boolean sneakLatched;
      private boolean sprintWasDown;
      private boolean sneakWasDown;

      private ToggleMovementInput(MovementInput original) {
         this.original = original;
         this.sprintWasDown = GameSettings.isKeyDown(ForgeToggleSprintMod.this.mc.gameSettings.keyBindSprint);
         this.sneakWasDown = GameSettings.isKeyDown(ForgeToggleSprintMod.this.mc.gameSettings.keyBindSneak);
      }

      @Override
      public void updatePlayerMoveState() {
         ForgeToggleSprintMod mod = ForgeToggleSprintMod.this;
         this.original.updatePlayerMoveState();
         this.moveForward = this.original.moveForward;
         this.moveStrafe = this.original.moveStrafe;
         this.jump = this.original.jump;
         this.sneak = this.original.sneak;
         KeyBinding sprint = mod.mc.gameSettings.keyBindSprint;
         boolean sprintDown = GameSettings.isKeyDown(sprint);
         boolean sneakDown = GameSettings.isKeyDown(mod.mc.gameSettings.keyBindSneak);
         EntityPlayerSP player = mod.player;
         boolean inGame = mod.mc.currentScreen == null && mod.mc.inGameHasFocus;
         boolean canToggle = inGame && !player.isRiding() && !player.capabilities.isFlying && !player.isSpectator();

         if (!mod.toggleSprint.getBooleanValue() || !player.isEntityAlive()) {
            this.sprintLatched = false;
         } else if (canToggle && sprintDown && !this.sprintWasDown) {
            this.sprintLatched = !this.sprintLatched;
         }
         if (!mod.toggleSneak.getBooleanValue() || !player.isEntityAlive() || player.isRiding() || player.capabilities.isFlying) {
            this.sneakLatched = false;
         } else if (canToggle && sneakDown && !this.sneakWasDown) {
            this.sneakLatched = !this.sneakLatched;
         }
         this.sprintWasDown = sprintDown;
         this.sneakWasDown = sneakDown;

         if (canToggle && this.sneakLatched && !this.sneak) {
            this.sneak = true;
            this.moveForward *= 0.3F;
            this.moveStrafe *= 0.3F;
         }
         if (canToggle && this.sprintLatched && !this.sneak) {
            mod.holdSprint(sprint);
         }
      }
   }
}
