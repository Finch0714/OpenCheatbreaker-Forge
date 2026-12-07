package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import java.util.Random;
import net.minecraft.item.ItemStack;

public class ForgeItemPhysicsMod extends AbstractMod {
   public final Setting rotationSpeed;
   private final Random random = new Random();
   private long lastFrameNanos = System.nanoTime();

   public ForgeItemPhysicsMod() {
      super("Item Physics");
      this.setDescription("Makes dropped items lie flat on the ground and tumble through the air.");
      this.setLabel("Item Physics", 1.0F);
      this.setCategories(ModCategory.MISC);
      this.rotationSpeed = new Setting(this, "Rotation Speed")
         .changeValue(50.0)
         .setRange(10.0, 100.0);
   }

   public void markTick() {
      this.lastFrameNanos = System.nanoTime();
   }

   public double getRotationDelta() {
      if (!this.mc.inGameHasFocus) {
         return 0.0;
      }
      long elapsed = System.nanoTime() - this.lastFrameNanos;
      if (elapsed < 0L) {
         elapsed = 0L;
      } else if (elapsed > 100_000_000L) {
         elapsed = 100_000_000L;
      }
      return elapsed / 2500000.0 * (this.rotationSpeed.getDoubleValue() / 1000.0);
   }

   public Random getRandom(int seed) {
      this.random.setSeed(seed);
      return this.random;
   }

   public int getModelCount(ItemStack stack) {
      if (stack.stackSize > 48) {
         return 5;
      }
      if (stack.stackSize > 32) {
         return 4;
      }
      if (stack.stackSize > 16) {
         return 3;
      }
      return stack.stackSize > 1 ? 2 : 1;
   }
}
