package com.cheatbreaker.forge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Bytecode transformer helper for combat, perspective, and particle Forge mods.
 * Designed to be delegated to from {@code AnimationTransformer.transform(...)}.
 */
public final class CombatTransformer implements Opcodes {
   private static final Logger LOGGER = LogManager.getLogger("OpenCheatBreaker Combat");
   private static final String HOOKS = "com/cheatbreaker/forge/CombatHooks";
   private static final String ENTITY = "Lnet/minecraft/entity/Entity;";
   private static final String LIVING = "Lnet/minecraft/entity/EntityLivingBase;";
   private static final String ENTITY_RENDERER = "Lnet/minecraft/client/renderer/EntityRenderer;";
   private static final String EFFECT_RENDERER = "Lnet/minecraft/client/particle/EffectRenderer;";
   private static final String ENTITY_FX = "Lnet/minecraft/client/particle/EntityFX;";
   private static final String PARTICLE_TYPES = "Lnet/minecraft/util/EnumParticleTypes;";
   private static final String BLOCK_POS = "Lnet/minecraft/util/BlockPos;";
   private static final String BLOCK_STATE = "Lnet/minecraft/block/state/IBlockState;";
   private static final String ENUM_FACING = "Lnet/minecraft/util/EnumFacing;";
   private static final String MOP = "Lnet/minecraft/util/MovingObjectPosition;";

   private CombatTransformer() {
   }

   public static byte[] transform(String name, String transformedName, byte[] bytes) {
      if (bytes == null || transformedName == null) {
         return bytes;
      }
      try {
         ClassNode type;
         switch (transformedName) {
            case "net.minecraft.client.renderer.EntityRenderer":
               type = read(bytes);
               patchEntityRenderer(type);
               break;
            case "net.minecraft.client.renderer.ItemRenderer":
               type = read(bytes);
               patchItemRenderer(type);
               break;
            case "net.minecraft.client.renderer.entity.RendererLivingEntity":
               type = read(bytes);
               patchSetBrightness(type);
               break;
            case "net.minecraft.client.renderer.entity.layers.LayerArmorBase":
               type = read(bytes);
               patchShouldCombineTextures(type);
               break;
            case "net.minecraft.entity.Entity":
               type = read(bytes);
               patchEntity(type);
               break;
            case "net.minecraft.client.particle.EffectRenderer":
               type = read(bytes);
               patchEffectRenderer(type);
               break;
            case "net.minecraft.client.renderer.entity.RenderManager":
               type = read(bytes);
               patchRenderManager(type);
               break;
            default:
               return bytes;
         }
         ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
         type.accept(writer);
         return writer.toByteArray();
      } catch (IllegalStateException exception) {
         LOGGER.warn("Skipping combat hooks for {}. {}", transformedName, exception.getMessage());
         return bytes;
      }
   }

   private static void patchEntityRenderer(ClassNode type) {
      // 1. Perspective FreeLook: capture mouse rotation in updateCameraAndRender
      MethodNode updateCamera = method(type, "updateCameraAndRender", "func_181560_a", "(FJ)V");
      boolean patchedAngles = false;
      for (AbstractInsnNode node : updateCamera.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "setAngles", "func_70082_c") && "(FF)V".equals(call.desc)) {
               updateCamera.instructions.set(call, hook("onCameraMouseMove", "(" + ENTITY + "FF)V"));
               patchedAngles = true;
            }
         }
      }
      require(patchedAngles, "Missing Entity.setAngles call in EntityRenderer.updateCameraAndRender");

      // 2. Perspective FreeLook: override camera yaw/pitch reads in orientCamera
      MethodNode orientCamera = method(type, "orientCamera", "func_78467_g", "(F)V");
      boolean patchedOrient = false;
      for (AbstractInsnNode node : orientCamera.instructions.toArray()) {
         if (node.getOpcode() == GETFIELD && node instanceof FieldInsnNode) {
            FieldInsnNode field = (FieldInsnNode)node;
            if (!"F".equals(field.desc)) {
               continue;
            }
            String replacement = null;
            if (matches(field.name, "rotationYaw", "field_70177_z")) {
               replacement = "getCameraYaw";
            } else if (matches(field.name, "rotationPitch", "field_70125_A")) {
               replacement = "getCameraPitch";
            } else if (matches(field.name, "prevRotationYaw", "field_70126_B")) {
               replacement = "getPrevCameraYaw";
            } else if (matches(field.name, "prevRotationPitch", "field_70127_C")) {
               replacement = "getPrevCameraPitch";
            }
            if (replacement != null) {
               orientCamera.instructions.set(field, hook(replacement, "(" + ENTITY + ")F"));
               patchedOrient = true;
            }
         }
      }
      require(patchedOrient, "Missing camera rotation field reads in EntityRenderer.orientCamera");

      // 3. HurtCam: override hurtCameraEffect
      MethodNode hurtCam = method(type, "hurtCameraEffect", "func_78482_e", "(F)V");
      InsnList guard = new InsnList();
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new VarInsnNode(FLOAD, 1));
      guard.add(hook("applyHurtCameraEffect", "(" + ENTITY_RENDERER + "F)Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      hurtCam.instructions.insert(guard);
   }

   private static void patchItemRenderer(ClassNode type) {
      MethodNode transform = method(type, "transformFirstPersonItem", "func_178096_b", "(FF)V");
      InsnList guard = new InsnList();
      guard.add(new VarInsnNode(FLOAD, 1));
      guard.add(new VarInsnNode(FLOAD, 2));
      guard.add(hook("applyFirstPersonTransform", "(FF)Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      transform.instructions.insert(guard);
   }

   private static void patchSetBrightness(ClassNode type) {
      MethodNode setBrightness = method(type, "setBrightness", "func_177092_a", "(" + LIVING + "FZ)Z");
      boolean patched = false;
      for (AbstractInsnNode node : setBrightness.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if ("java/nio/FloatBuffer".equals(call.owner) && "flip".equals(call.name) && "()Ljava/nio/Buffer;".equals(call.desc)) {
               InsnList inject = new InsnList();
               inject.add(new InsnNode(DUP));
               inject.add(new VarInsnNode(ALOAD, 1));
               inject.add(new VarInsnNode(FLOAD, 2));
               inject.add(hook("applyHitColor", "(Ljava/nio/FloatBuffer;" + LIVING + "F)V"));
               setBrightness.instructions.insertBefore(call, inject);
               patched = true;
               break;
            }
         }
      }
      require(patched, "Missing FloatBuffer.flip() in RendererLivingEntity.setBrightness");
   }

   private static void patchShouldCombineTextures(ClassNode type) {
      MethodNode combine = method(type, "shouldCombineTextures", "func_177142_b", "()Z");
      boolean patched = false;
      for (AbstractInsnNode node : combine.instructions.toArray()) {
         if (node.getOpcode() == IRETURN) {
            combine.instructions.insertBefore(node, hook("shouldCombineArmorTextures", "(Z)Z"));
            patched = true;
         }
      }
      require(patched, "Missing IRETURN in LayerArmorBase.shouldCombineTextures");
   }

   private static void patchEntity(ClassNode type) {
      // 1. HurtCam directional knockback: capture incoming velocity before motion fields are overwritten
      MethodNode setVelocity = method(type, "setVelocity", "func_70016_h", "(DDD)V");
      InsnList velocityHook = new InsnList();
      velocityHook.add(new VarInsnNode(ALOAD, 0));
      velocityHook.add(new VarInsnNode(DLOAD, 1));
      velocityHook.add(new VarInsnNode(DLOAD, 3));
      velocityHook.add(new VarInsnNode(DLOAD, 5));
      velocityHook.add(hook("onEntitySetVelocity", "(" + ENTITY + "DDD)V"));
      setVelocity.instructions.insert(velocityHook);

      // 2. Particles: toggle sprinting particles
      MethodNode running = method(type, "createRunningParticles", "func_174808_Z", "()V");
      InsnList guard = new InsnList();
      guard.add(hook("shouldCreateRunningParticles", "()Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFNE, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      running.instructions.insert(guard);
   }

   private static void patchEffectRenderer(ClassNode type) {
      // 1. Block breaking particles
      insertVoidGuard(
         method(type, "addBlockDestroyEffects", "func_180533_a", "(" + BLOCK_POS + BLOCK_STATE + ")V"),
         "shouldShowBlockBreakingParticles"
      );
      insertVoidGuard(
         method(type, "addBlockHitEffects", "func_180532_a", "(" + BLOCK_POS + ENUM_FACING + ")V"),
         "shouldShowBlockBreakingParticles"
      );
      // Also guard Forge's MovingObjectPosition overload if present
      MethodNode forgeHitEffects = findMethod(type, "addBlockHitEffects", "addBlockHitEffects", "(" + BLOCK_POS + MOP + ")V");
      if (forgeHitEffects != null) {
         insertVoidGuard(forgeHitEffects, "shouldShowBlockBreakingParticles");
      }

      // 2. Attack crit / sharpness particle multiplier & toggle
      MethodNode emit = method(type, "emitParticleAtEntity", "func_178926_a", "(" + ENTITY + PARTICLE_TYPES + ")V");
      InsnList emitGuard = new InsnList();
      emitGuard.add(new VarInsnNode(ALOAD, 0));
      emitGuard.add(new VarInsnNode(ALOAD, 1));
      emitGuard.add(new VarInsnNode(ALOAD, 2));
      emitGuard.add(hook("onEmitParticleAtEntity", "(" + EFFECT_RENDERER + ENTITY + PARTICLE_TYPES + ")Z"));
      LabelNode emitVanilla = new LabelNode();
      emitGuard.add(new JumpInsnNode(IFEQ, emitVanilla));
      emitGuard.add(new InsnNode(RETURN));
      emitGuard.add(emitVanilla);
      emitGuard.add(new FrameNode(F_SAME, 0, null, 0, null));
      emit.instructions.insert(emitGuard);

      // 3. Potion splash & active effect particles (toggle + opacity before addEffect sorts translucent layer)
      MethodNode spawn = method(type, "spawnEffectParticle", "func_178927_a", "(IDDDDDD[I)" + ENTITY_FX);
      InsnList spawnGuard = new InsnList();
      spawnGuard.add(new VarInsnNode(ILOAD, 1));
      spawnGuard.add(hook("shouldSpawnEffectParticle", "(I)Z"));
      LabelNode spawnVanilla = new LabelNode();
      spawnGuard.add(new JumpInsnNode(IFNE, spawnVanilla));
      spawnGuard.add(new InsnNode(ACONST_NULL));
      spawnGuard.add(new InsnNode(ARETURN));
      spawnGuard.add(spawnVanilla);
      spawnGuard.add(new FrameNode(F_SAME, 0, null, 0, null));
      spawn.instructions.insert(spawnGuard);

      boolean patchedOpacity = false;
      for (AbstractInsnNode node : spawn.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode)node;
            if (matches(call.name, "addEffect", "func_78873_a") && ("(" + ENTITY_FX + ")V").equals(call.desc)) {
               InsnList opacity = new InsnList();
               opacity.add(new InsnNode(DUP));
               opacity.add(new VarInsnNode(ILOAD, 1));
               opacity.add(hook("onSpawnEffectParticle", "(" + ENTITY_FX + "I)V"));
               spawn.instructions.insertBefore(call, opacity);
               patchedOpacity = true;
               break;
            }
         }
      }
      require(patchedOpacity, "Missing EffectRenderer.addEffect call in spawnEffectParticle");
   }

   private static void patchRenderManager(ClassNode type) {
      MethodNode debugBox = method(type, "renderDebugBoundingBox", "func_85094_b", "(" + ENTITY + "DDDFF)V");
      InsnList guard = new InsnList();
      guard.add(hook("shouldSuppressVanillaHitbox", "()Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      debugBox.instructions.insert(guard);
   }

   private static void insertVoidGuard(MethodNode method, String booleanHookName) {
      InsnList guard = new InsnList();
      guard.add(hook(booleanHookName, "()Z"));
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFNE, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      method.instructions.insert(guard);
   }

   private static ClassNode read(byte[] bytes) {
      ClassNode type = new ClassNode(ASM5);
      new ClassReader(bytes).accept(type, 0);
      return type;
   }

   private static MethodNode method(ClassNode type, String mcp, String srg, String descriptor) {
      MethodNode found = findMethod(type, mcp, srg, descriptor);
      if (found == null) {
         throw new IllegalStateException("Missing method " + mcp + descriptor);
      }
      return found;
   }

   private static MethodNode findMethod(ClassNode type, String mcp, String srg, String descriptor) {
      for (MethodNode method : type.methods) {
         if (matches(method.name, mcp, srg) && method.desc.equals(descriptor)) {
            return method;
         }
      }
      return null;
   }

   private static boolean matches(String actual, String mcp, String srg) {
      return actual.equals(mcp) || actual.equals(srg);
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
