package com.cheatbreaker.forge.animation;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("OpenCheatBreakerAnimations")
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.SortingIndex(1100)
@IFMLLoadingPlugin.TransformerExclusions({
   "com.cheatbreaker.forge.animation.AnimationTransformer",
   "com.cheatbreaker.forge.CombatTransformer",
   "com.cheatbreaker.forge.VisualTransformer",
   "com.cheatbreaker.forge.UtilityTransformer"
})
public final class AnimationLoadingPlugin implements IFMLLoadingPlugin {
   @Override
   public String[] getASMTransformerClass() {
      return new String[] { "com.cheatbreaker.forge.animation.AnimationTransformer" };
   }

   @Override
   public String getModContainerClass() {
      return null;
   }

   @Override
   public String getSetupClass() {
      return null;
   }

   @Override
   public void injectData(Map<String, Object> data) {
   }

   @Override
   public String getAccessTransformerClass() {
      return null;
   }
}
