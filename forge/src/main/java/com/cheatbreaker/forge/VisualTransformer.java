package com.cheatbreaker.forge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Bytecode transformer helper for visual and QoL Forge mods.
 * Designed to be delegated to from {@code AnimationTransformer.transform(...)}.
 */
public final class VisualTransformer implements Opcodes {
   private static final Logger LOGGER = LogManager.getLogger("OpenCheatBreaker Visuals");
   private static final String HOOKS = "com/cheatbreaker/forge/VisualHooks";
   private static final String WORLD = "net/minecraft/world/World";
   private static final String WORLD_CLIENT = "net/minecraft/client/multiplayer/WorldClient";
   private static final String BIOME = "net/minecraft/world/biome/BiomeGenBase";
   private static final String CHUNK_MANAGER = "net/minecraft/world/biome/WorldChunkManager";
   private static final String RENDER_ITEM = "net/minecraft/client/renderer/entity/RenderItem";
   private static final String GL = "net/minecraft/client/renderer/GlStateManager";
   private static final String STACK = "Lnet/minecraft/item/ItemStack;";
   private static final String MODEL = "Lnet/minecraft/client/resources/model/IBakedModel;";
   private static final String ENTITY = "Lnet/minecraft/entity/Entity;";
   private static final String LIVING = "Lnet/minecraft/entity/EntityLivingBase;";
   private static final String ENTITY_ITEM = "Lnet/minecraft/entity/item/EntityItem;";
   private static final String BLOCK_POS = "Lnet/minecraft/util/BlockPos;";
   private static final String TRANSFORM_TYPE = "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;";

   private VisualTransformer() {
   }

   public static byte[] transform(String name, String transformedName, byte[] bytes) {
      if (bytes == null || transformedName == null) {
         return bytes;
      }
      try {
         ClassNode type;
         switch (transformedName) {
            case "net.minecraft.client.network.NetHandlerPlayClient":
               type = read(bytes);
               patchTimeUpdate(type);
               break;
            case "net.minecraft.client.renderer.EntityRenderer":
               type = read(bytes);
               patchWeatherAndZoom(type);
               break;
            case "net.minecraft.client.renderer.RenderGlobal":
               type = read(bytes);
               patchHorizon(type);
               break;
            case "net.minecraft.client.renderer.entity.RenderItem":
               type = read(bytes);
               patchRenderItem(type);
               break;
            case "net.minecraft.client.renderer.entity.layers.LayerArmorBase":
               type = read(bytes);
               patchArmorGlint(type);
               break;
            case "net.minecraft.client.renderer.entity.Render":
               type = read(bytes);
               patchRenderLabel(type);
               break;
            case "net.minecraft.client.renderer.entity.RendererLivingEntity":
               type = read(bytes);
               patchCanRenderName(type);
               break;
            case "net.minecraft.client.renderer.entity.RenderEntityItem":
               type = read(bytes);
               patchItemPhysics(type);
               break;
            case "net.minecraft.client.settings.GameSettings":
               type = read(bytes);
               patchSaveOptions(type);
               break;
            default:
               return bytes;
         }
         ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
         type.accept(writer);
         return writer.toByteArray();
      } catch (IllegalStateException exception) {
         LOGGER.warn("Skipping visual hooks for {}. {}", transformedName, exception.getMessage());
         return bytes;
      }
   }

   private static void patchTimeUpdate(ClassNode type) {
      MethodNode method = method(type, "handleTimeUpdate", "func_147285_a",
         "(Lnet/minecraft/network/play/server/S03PacketTimeUpdate;)V");
      boolean patched = false;
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "setWorldTime", "func_72877_b") && "(J)V".equals(call.desc)) {
               method.instructions.set(call, hook("onServerTimeUpdate", "(L" + WORLD_CLIENT + ";J)V"));
               patched = true;
            }
         }
      }
      require(patched, "Missing setWorldTime call in handleTimeUpdate");
   }

   private static void patchWeatherAndZoom(ClassNode type) {
      MethodNode rainSnow = method(type, "renderRainSnow", "func_78474_d", "(F)V");
      boolean patchedStrength = false;
      boolean patchedBiome = false;
      boolean patchedTemp = false;
      boolean patchedHeight = false;
      for (AbstractInsnNode node : rainSnow.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "getRainStrength", "func_72867_j") && "(F)F".equals(call.desc)) {
               rainSnow.instructions.set(call, hook("getWeatherRainStrength", "(L" + WORLD + ";F)F"));
               patchedStrength = true;
            } else if (BIOME.equals(call.owner) && matches(call.name, "canSpawnLightningBolt", "func_76738_d") && "()Z".equals(call.desc)) {
               rainSnow.instructions.set(call, hook("canSpawnLightningBolt", "(L" + BIOME + ";)Z"));
               patchedBiome = true;
            } else if (CHUNK_MANAGER.equals(call.owner) && matches(call.name, "getTemperatureAtHeight", "func_76939_a") && "(FI)F".equals(call.desc)) {
               rainSnow.instructions.set(call, hook("getTemperatureAtHeight", "(L" + CHUNK_MANAGER + ";FI)F"));
               patchedTemp = true;
            } else if (matches(call.name, "getPrecipitationHeight", "func_175725_q") && ("(" + BLOCK_POS + ")" + BLOCK_POS).equals(call.desc)) {
               rainSnow.instructions.set(call, hook("getPrecipitationHeight", "(L" + WORLD + ";" + BLOCK_POS + ")" + BLOCK_POS));
               patchedHeight = true;
            }
         }
      }
      require(patchedStrength && patchedBiome && patchedTemp && patchedHeight,
         "Incomplete renderRainSnow weather hooks");

      MethodNode particles = method(type, "addRainParticles", "func_78484_h", "()V");
      boolean patchedParticles = false;
      for (AbstractInsnNode node : particles.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "getRainStrength", "func_72867_j") && "(F)F".equals(call.desc)) {
               particles.instructions.set(call, hook("getRainParticleStrength", "(L" + WORLD + ";F)F"));
               patchedParticles = true;
            }
         }
      }
      require(patchedParticles, "Missing getRainStrength call in addRainParticles");

      MethodNode fov = method(type, "getFOVModifier", "func_78481_a", "(FZ)F");
      boolean patchedFov = false;
      for (AbstractInsnNode node : fov.instructions.toArray()) {
         if (node.getOpcode() == FRETURN) {
            InsnList inject = new InsnList();
            inject.add(new VarInsnNode(ILOAD, 2));
            inject.add(hook("modifyZoomFov", "(FZ)F"));
            fov.instructions.insertBefore(node, inject);
            patchedFov = true;
         }
      }
      require(patchedFov, "Missing FRETURN in getFOVModifier");
   }

   private static void patchHorizon(ClassNode type) {
      MethodNode sky = method(type, "renderSky", "func_174976_a", "(FI)V");
      boolean patched = false;
      for (AbstractInsnNode node : sky.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "getHorizon", "func_72919_O") && "()D".equals(call.desc)) {
               sky.instructions.set(call, hook("getHorizon", "(L" + WORLD + ";)D"));
               patched = true;
            }
         }
      }
      require(patched, "Missing getHorizon call in renderSky");
   }

   private static void patchRenderItem(ClassNode type) {
      // 1. Tag GUI context around renderItemIntoGUI
      MethodNode guiItem = method(type, "renderItemIntoGUI", "func_175042_a", "(" + STACK + "II)V");
      wrapWithGlintContext(guiItem, "inventory");

      // 2. Tag held context around renderItemModelForEntity
      MethodNode heldItem = method(type, "renderItemModelForEntity", "func_175049_a",
         "(" + STACK + LIVING + TRANSFORM_TYPE + ")V");
      wrapWithGlintContext(heldItem, "held");

      // 3. Tag transform-based context around renderItem(ItemStack, TransformType)
      MethodNode transformedItem = method(type, "renderItem", "func_181564_a", "(" + STACK + TRANSFORM_TYPE + ")V");
      wrapWithTransformGlintContext(transformedItem, 2);

      // 4. Intercept renderModel / renderEffect inside renderItem(ItemStack, IBakedModel)
      MethodNode renderItem = method(type, "renderItem", "func_180454_a", "(" + STACK + MODEL + ")V");
      boolean patchedEffect = false;
      boolean patchedModel = false;
      for (AbstractInsnNode node : renderItem.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (RENDER_ITEM.equals(call.owner) && matches(call.name, "renderModel", "func_175045_a")
               && ("(" + MODEL + STACK + ")V").equals(call.desc)) {
               InsnList pre = new InsnList();
               pre.add(new VarInsnNode(ALOAD, 0));
               pre.add(new VarInsnNode(ALOAD, 1));
               pre.add(new VarInsnNode(ALOAD, 2));
               pre.add(hook("preRenderItemModel", "(L" + RENDER_ITEM + ";" + STACK + MODEL + ")V"));
               renderItem.instructions.insertBefore(call, pre);

               InsnList post = new InsnList();
               post.add(new VarInsnNode(ALOAD, 0));
               post.add(new VarInsnNode(ALOAD, 1));
               post.add(new VarInsnNode(ALOAD, 2));
               post.add(hook("postRenderItemModel", "(L" + RENDER_ITEM + ";" + STACK + MODEL + ")V"));
               renderItem.instructions.insert(call, post);
               patchedModel = true;
            } else if (RENDER_ITEM.equals(call.owner) && matches(call.name, "renderEffect", "func_180451_a")
               && ("(" + MODEL + ")V").equals(call.desc)) {
               renderItem.instructions.insertBefore(call, new VarInsnNode(ALOAD, 1));
               renderItem.instructions.set(call, hook("renderItemEffect", "(L" + RENDER_ITEM + ";" + MODEL + STACK + ")V"));
               patchedEffect = true;
            }
         }
      }
      require(patchedModel && patchedEffect, "Incomplete RenderItem.renderItem hooks");

      // 5. Override vanilla glint color (-8372020) inside renderEffect
      MethodNode effect = method(type, "renderEffect", "func_180451_a", "(" + MODEL + ")V");
      int colorReplacements = 0;
      for (AbstractInsnNode node : effect.instructions.toArray()) {
         if (node instanceof LdcInsnNode && Integer.valueOf(-8372020).equals(((LdcInsnNode)node).cst)) {
            effect.instructions.insert(node, hook("getItemGlintColor", "(I)I"));
            colorReplacements++;
         }
      }
      require(colorReplacements >= 1, "Missing -8372020 color constant in renderEffect");
   }

   private static void patchArmorGlint(ClassNode type) {
      MethodNode glint = method(type, "renderGlint", "func_177183_a",
         "(" + LIVING + "Lnet/minecraft/client/model/ModelBase;FFFFFFF)V");
      InsnList guard = new InsnList();
      guard.add(hook("shouldSkipArmorGlint", "()Z"));
      LabelNode proceed = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, proceed));
      guard.add(new InsnNode(RETURN));
      guard.add(proceed);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      glint.instructions.insert(guard);

      boolean patchedColor = false;
      for (AbstractInsnNode node : glint.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (GL.equals(call.owner) && matches(call.name, "color", "func_179131_c") && "(FFFF)V".equals(call.desc)) {
               AbstractInsnNode prev = previousInstruction(call);
               if (prev instanceof LdcInsnNode && Float.valueOf(1.0F).equals(((LdcInsnNode)prev).cst)) {
                  // Only tint the colored glint pass (not the final reset 1,1,1,1 pass)
                  AbstractInsnNode p2 = previousInstruction(prev);
                  if (!(p2 instanceof LdcInsnNode && Float.valueOf(1.0F).equals(((LdcInsnNode)p2).cst))) {
                     glint.instructions.set(call, hook("applyArmorGlintColor", "(FFFF)V"));
                     patchedColor = true;
                  }
               } else if (prev.getOpcode() == FCONST_1) {
                  AbstractInsnNode p2 = previousInstruction(prev);
                  if (p2.getOpcode() != FCONST_1) {
                     glint.instructions.set(call, hook("applyArmorGlintColor", "(FFFF)V"));
                     patchedColor = true;
                  }
               }
            }
         }
      }
      require(patchedColor, "Missing GlStateManager.color call in LayerArmorBase glint");
   }

   private static void patchRenderLabel(ClassNode type) {
      MethodNode label = method(type, "renderLivingLabel", "func_147906_a",
         "(" + ENTITY + "Ljava/lang/String;DDDI)V");
      InsnList guard = new InsnList();
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new VarInsnNode(ALOAD, 1));
      guard.add(new VarInsnNode(ALOAD, 2));
      guard.add(new VarInsnNode(DLOAD, 3));
      guard.add(new VarInsnNode(DLOAD, 5));
      guard.add(new VarInsnNode(DLOAD, 7));
      guard.add(new VarInsnNode(ILOAD, 9));
      guard.add(hook("renderCustomLivingLabel",
         "(Lnet/minecraft/client/renderer/entity/Render;" + ENTITY + "Ljava/lang/String;DDDI)Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      label.instructions.insert(guard);
   }

   private static void patchCanRenderName(ClassNode type) {
      MethodNode canRender = method(type, "canRenderName", "func_110813_b", "(" + LIVING + ")Z");
      boolean patched = false;
      for (AbstractInsnNode node : canRender.instructions.toArray()) {
         if (node.getOpcode() == IRETURN) {
            InsnList inject = new InsnList();
            // Stack has [Z]; reorder to [EntityLivingBase, Z]
            inject.add(new VarInsnNode(ALOAD, 1));
            inject.add(new InsnNode(SWAP));
            inject.add(hook("canRenderName", "(" + LIVING + "Z)Z"));
            canRender.instructions.insertBefore(node, inject);
            patched = true;
         }
      }
      require(patched, "Missing IRETURN in canRenderName");
   }

   private static void patchItemPhysics(ClassNode type) {
      MethodNode doRender = method(type, "doRender", "func_76986_a", "(" + ENTITY_ITEM + "DDDFF)V");
      InsnList guard = new InsnList();
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new VarInsnNode(ALOAD, 1));
      guard.add(new VarInsnNode(DLOAD, 2));
      guard.add(new VarInsnNode(DLOAD, 4));
      guard.add(new VarInsnNode(DLOAD, 6));
      guard.add(new VarInsnNode(FLOAD, 8));
      guard.add(new VarInsnNode(FLOAD, 9));
      guard.add(hook("renderItemPhysics",
         "(Lnet/minecraft/client/renderer/entity/RenderEntityItem;" + ENTITY_ITEM + "DDDFF)Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      doRender.instructions.insert(guard);
   }

   private static void patchSaveOptions(ClassNode type) {
      MethodNode save = method(type, "saveOptions", "func_74303_b", "()V");
      save.instructions.insert(hook("beforeSaveOptions", "()V"));
      for (AbstractInsnNode node : save.instructions.toArray()) {
         if (node.getOpcode() == RETURN) {
            save.instructions.insertBefore(node, hook("afterSaveOptions", "()V"));
         }
      }
   }

   private static void wrapWithGlintContext(MethodNode method, String context) {
      InsnList enter = new InsnList();
      enter.add(new LdcInsnNode(context));
      enter.add(hook("pushGlintContext", "(Ljava/lang/String;)V"));
      method.instructions.insert(enter);
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node.getOpcode() == RETURN) {
            method.instructions.insertBefore(node, hook("popGlintContext", "()V"));
         }
      }
   }

   private static void wrapWithTransformGlintContext(MethodNode method, int transformVarIndex) {
      InsnList enter = new InsnList();
      enter.add(new VarInsnNode(ALOAD, transformVarIndex));
      enter.add(hook("pushTransformGlintContext", "(Ljava/lang/Object;)V"));
      method.instructions.insert(enter);
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node.getOpcode() == RETURN) {
            method.instructions.insertBefore(node, hook("popGlintContext", "()V"));
         }
      }
   }

   private static ClassNode read(byte[] bytes) {
      ClassNode type = new ClassNode(ASM5);
      new ClassReader(bytes).accept(type, 0);
      return type;
   }

   private static MethodNode method(ClassNode type, String mcp, String srg, String descriptor) {
      for (MethodNode method : type.methods) {
         if (matches(method.name, mcp, srg) && method.desc.equals(descriptor)) {
            return method;
         }
      }
      throw new IllegalStateException("Missing method " + mcp + descriptor);
   }

   private static boolean matches(String actual, String mcp, String srg) {
      return actual.equals(mcp) || actual.equals(srg);
   }

   private static AbstractInsnNode previousInstruction(AbstractInsnNode node) {
      do {
         node = node.getPrevious();
      } while (node != null && node.getOpcode() < 0);
      require(node != null, "Missing instruction before call");
      return node;
   }

   private static MethodInsnNode hook(String name, String descriptor) {
      return new MethodInsnNode(INVOKESTATIC, HOOKS, name, descriptor, false);
   }

   private static void require(boolean condition, String message) {
      if (!condition) {
         throw new IllegalStateException(message);
      }
   }
}
