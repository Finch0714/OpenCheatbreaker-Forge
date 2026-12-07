package com.cheatbreaker.forge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** ASM bytecode helper for utility mods (Nick Hider text and skin hooks), delegated to by AnimationTransformer. */
public final class UtilityTransformer implements Opcodes {
   private static final Logger LOGGER = LogManager.getLogger("OpenCheatBreaker Utilities");
   private static final String HOOKS = "com/cheatbreaker/forge/UtilityHooks";
   private static final String PLAYER = "Lnet/minecraft/client/entity/AbstractClientPlayer;";
   private static final String PLAYER_INFO = "Lnet/minecraft/client/network/NetworkPlayerInfo;";
   private static final String RESOURCE_LOCATION = "Lnet/minecraft/util/ResourceLocation;";
   private static volatile boolean fontRendererPatched;

   private UtilityTransformer() {
   }

   public static boolean isFontRendererPatched() {
      return fontRendererPatched;
   }

   public static byte[] transform(String transformedName, byte[] bytes) {
      if (bytes == null || transformedName == null) {
         return bytes;
      }
      try {
         ClassNode type;
         switch (transformedName) {
            case "net.minecraft.client.gui.FontRenderer":
               type = read(bytes);
               patchFontRenderer(type);
               fontRendererPatched = true;
               break;
            case "net.minecraft.client.entity.AbstractClientPlayer":
               type = read(bytes);
               patchAbstractClientPlayer(type);
               break;
            case "net.minecraft.client.network.NetworkPlayerInfo":
               type = read(bytes);
               patchNetworkPlayerInfo(type);
               break;
            default:
               return bytes;
         }
         ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
         type.accept(writer);
         return writer.toByteArray();
      } catch (IllegalStateException exception) {
         LOGGER.warn("Skipping utility hooks for {}. {}", transformedName, exception.getMessage());
         return bytes;
      }
   }

   private static void patchFontRenderer(ClassNode type) {
      patchStringArgument(method(type, "renderString", "func_180455_b", "(Ljava/lang/String;FFIZ)I"));
      patchStringArgument(method(type, "getStringWidth", "func_78256_a", "(Ljava/lang/String;)I"));
   }

   private static void patchStringArgument(MethodNode method) {
      InsnList inject = new InsnList();
      inject.add(new VarInsnNode(ALOAD, 1));
      inject.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "formatText", "(Ljava/lang/String;)Ljava/lang/String;", false));
      inject.add(new VarInsnNode(ASTORE, 1));
      method.instructions.insert(inject);
   }

   private static void patchAbstractClientPlayer(ClassNode type) {
      patchReturnWithSelf(
         method(type, "getLocationSkin", "func_110306_p", "()" + RESOURCE_LOCATION),
         "resolvePlayerSkin",
         "(" + PLAYER + RESOURCE_LOCATION + ")" + RESOURCE_LOCATION
      );
      patchReturnWithSelf(
         method(type, "getSkinType", "func_175154_l", "()Ljava/lang/String;"),
         "resolveSkinType",
         "(" + PLAYER + "Ljava/lang/String;)Ljava/lang/String;"
      );
   }

   private static void patchNetworkPlayerInfo(ClassNode type) {
      patchReturnWithSelf(
         method(type, "getLocationSkin", "func_178837_g", "()" + RESOURCE_LOCATION),
         "resolvePlayerInfoSkin",
         "(" + PLAYER_INFO + RESOURCE_LOCATION + ")" + RESOURCE_LOCATION
      );
      patchReturnWithSelf(
         method(type, "getSkinType", "func_178851_f", "()Ljava/lang/String;"),
         "resolvePlayerInfoSkinType",
         "(" + PLAYER_INFO + "Ljava/lang/String;)Ljava/lang/String;"
      );
   }

   private static void patchReturnWithSelf(MethodNode method, String hookName, String hookDesc) {
      boolean patched = false;
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node.getOpcode() == ARETURN) {
            InsnList inject = new InsnList();
            inject.add(new VarInsnNode(ALOAD, 0));
            inject.add(new InsnNode(SWAP));
            inject.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hookName, hookDesc, false));
            method.instructions.insertBefore(node, inject);
            patched = true;
         }
      }
      if (!patched) {
         throw new IllegalStateException("Missing ARETURN in " + method.name);
      }
   }

   private static ClassNode read(byte[] bytes) {
      ClassNode type = new ClassNode(ASM5);
      new ClassReader(bytes).accept(type, 0);
      return type;
   }

   private static MethodNode method(ClassNode type, String mcp, String srg, String descriptor) {
      for (MethodNode method : type.methods) {
         if ((method.name.equals(mcp) || method.name.equals(srg)) && method.desc.equals(descriptor)) {
            return method;
         }
      }
      throw new IllegalStateException("Missing method " + mcp + descriptor);
   }
}
