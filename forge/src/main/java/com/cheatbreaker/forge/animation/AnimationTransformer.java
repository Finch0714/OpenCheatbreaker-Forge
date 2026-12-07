package com.cheatbreaker.forge.animation;

import com.cheatbreaker.forge.CombatTransformer;
import com.cheatbreaker.forge.UtilityTransformer;
import com.cheatbreaker.forge.VisualTransformer;
import java.util.ArrayList;
import java.util.List;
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
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import net.minecraft.launchwrapper.IClassTransformer;

public final class AnimationTransformer implements IClassTransformer, Opcodes {
   private static final Logger LOGGER = LogManager.getLogger("OpenCheatBreaker Animations");
   private static final String HOOKS = "com/cheatbreaker/forge/animation/AnimationHooks";
   private static final String ITEM_RENDERER = "net/minecraft/client/renderer/ItemRenderer";
   private static final String GL = "net/minecraft/client/renderer/GlStateManager";
   private static final String ENTITY = "Lnet/minecraft/entity/Entity;";
   private static final String LIVING = "Lnet/minecraft/entity/EntityLivingBase;";
   private static final String PLAYER = "Lnet/minecraft/client/entity/AbstractClientPlayer;";
   private static final String STACK = "Lnet/minecraft/item/ItemStack;";
   private static final String MODEL = "Lnet/minecraft/client/resources/model/IBakedModel;";
   private static final String LAYER = "(" + LIVING + "FFFFFFF)V";
   private static final String HELD = "(" + LIVING + STACK
      + "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V";

   @Override
   public byte[] transform(String name, String transformedName, byte[] bytes) {
      if (bytes == null || transformedName == null) {
         return bytes;
      }
      byte[] result = bytes;
      try {
         ClassNode type = null;
         switch (transformedName) {
            case "net.minecraft.client.Minecraft":
               type = read(bytes);
               patchMiss(type);
               break;
            case "net.minecraft.client.renderer.ItemRenderer":
               type = read(bytes);
               patchItemRenderer(type);
               break;
            case "net.minecraft.client.renderer.EntityRenderer":
               type = read(bytes);
               patchCamera(type);
               break;
            case "net.minecraft.client.renderer.entity.layers.LayerHeldItem":
               type = read(bytes);
               patchHeldItem(method(type, "doRenderLayer", "func_177141_a", LAYER));
               break;
            case "net.minecraft.client.model.ModelBiped":
               type = read(bytes);
               patchArm(type);
               break;
            case "net.minecraft.client.renderer.entity.RenderEntityItem":
               type = read(bytes);
               patchDroppedItem(type);
               break;
            case "net.minecraftforge.client.GuiIngameForge":
               type = read(bytes);
               patchHearts(type);
               break;
            case "net.minecraft.client.renderer.entity.RendererLivingEntity":
               type = read(bytes);
               patchLiving(type);
               break;
            case "net.minecraft.client.renderer.entity.layers.LayerArmorBase":
               type = read(bytes);
               patchArmor(type);
               break;
            case "net.minecraft.client.renderer.entity.RenderItem":
               type = read(bytes);
               patchGlint(type);
               break;
            default:
               break;
         }
         if (type != null) {
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            result = writer.toByteArray();
         }
      } catch (IllegalStateException exception) {
         LOGGER.warn("Skipping legacy animations for {}. {}", transformedName, exception.getMessage());
      }
      result = CombatTransformer.transform(name, transformedName, result);
      result = VisualTransformer.transform(name, transformedName, result);
      result = UtilityTransformer.transform(transformedName, result);
      return result;
   }

   private static void patchMiss(ClassNode type) {
      MethodNode click = method(type, "clickMouse", "func_147116_af", "()V");
      for (AbstractInsnNode node : click.instructions.toArray()) {
         if (node.getOpcode() == GETFIELD && matches(((FieldInsnNode) node).name, "leftClickCounter", "field_71429_W")) {
            click.instructions.insert(node, hook("showMiss", "(I)V"));
            click.instructions.insert(node, new InsnNode(DUP));
            return;
         }
      }
      throw new IllegalStateException("Missing mouse cooldown check");
   }

   private static void patchItemRenderer(ClassNode type) {
      MethodNode hand = method(type, "renderItemInFirstPerson", "func_78440_a", "(F)V");
      redirect(hand, onlyCall(hand, null, "getSwingProgress", "func_70678_g", "(F)F"), "swing", "(" + LIVING + "F)F");
      List<MethodInsnNode> transforms = calls(hand, ITEM_RENDERER, "transformFirstPersonItem", "func_178096_b", "(FF)V", 5);
      // The switch visits NONE, consume, block, bow and the ordinary swing in that order.
      for (int index = 1; index <= 3; index++) {
         MethodInsnNode transform = transforms.get(index);
         AbstractInsnNode zeroSwing = previousInstruction(transform);
         require(zeroSwing.getOpcode() == FCONST_0, "Expected zero swing in the item-use pose");
         hand.instructions.set(zeroSwing, new VarInsnNode(FLOAD, 4));
         hand.instructions.insertBefore(transform, hook("useSwing", "(F)F"));
      }
      patchHeldItem(hand);

      guard(method(type, "func_178103_d", "func_178103_d", "()V"), hook("block", "()Z"));
      guard(method(type, "func_178104_a", "func_178104_a", "(" + PLAYER + "F)V"),
         new VarInsnNode(ALOAD, 1), new VarInsnNode(FLOAD, 2), hook("consume", "(" + PLAYER + "F)Z"));
      guard(method(type, "func_178098_a", "func_178098_a", "(F" + PLAYER + ")V"),
         new VarInsnNode(FLOAD, 1), new VarInsnNode(ALOAD, 2), hook("bow", "(F" + PLAYER + ")Z"));

      MethodNode equip = method(type, "updateEquippedItem", "func_78441_a", "()V");
      String reequip = "(" + STACK + STACK + "Z)Z";
      redirect(equip, onlyCall(equip, "net/minecraft/item/Item", "shouldCauseReequipAnimation", "shouldCauseReequipAnimation", reequip),
         "reequip", "(Lnet/minecraft/item/Item;" + reequip.substring(1));
   }

   private static void patchHeldItem(MethodNode method) {
      redirect(method, onlyCall(method, ITEM_RENDERER, "renderItem", "func_178099_a", HELD),
         "renderHeldItem", "(L" + ITEM_RENDERER + ";" + HELD.substring(1));
   }

   private static void patchCamera(ClassNode type) {
      MethodNode camera = method(type, "orientCamera", "func_78467_g", "(F)V");
      MethodInsnNode eye = onlyCall(camera, "net/minecraft/entity/Entity", "getEyeHeight", "func_70047_e", "()F");
      camera.instructions.insertBefore(eye, new VarInsnNode(FLOAD, 1));
      redirect(camera, eye, "eyeHeight", "(" + ENTITY + "F)F");
   }

   private static void patchArm(ClassNode type) {
      MethodNode angles = method(type, "setRotationAngles", "func_78087_a", "(FFFFFF" + ENTITY + ")V");
      LdcInsnNode blockYaw = constant(angles, -0.5235988F);
      angles.instructions.insert(blockYaw, hook("blockArmAngle", "(F" + ENTITY + ")F"));
      angles.instructions.insert(blockYaw, new VarInsnNode(ALOAD, 7));
   }

   private static void patchDroppedItem(ClassNode type) {
      MethodNode pose = method(type, "func_177077_a", "func_177077_a", "(Lnet/minecraft/entity/item/EntityItem;DDDF" + MODEL + ")I");
      MethodInsnNode rotate = onlyCall(pose, GL, "rotate", "func_179114_b", "(FFFF)V");
      pose.instructions.insertBefore(rotate, new VarInsnNode(ILOAD, 12));
      redirect(pose, rotate, "droppedRotation", "(FFFFZ)V");
   }

   private static void patchHearts(ClassNode type) {
      MethodNode hearts = method(type, "renderHealth", "renderHealth", "(II)V");
      List<VarInsnNode> flashChecks = new ArrayList<>();
      for (AbstractInsnNode node : hearts.instructions.toArray()) {
         if (node instanceof VarInsnNode && node.getOpcode() == ILOAD && ((VarInsnNode) node).var == 5) {
            flashChecks.add((VarInsnNode) node);
         }
      }
      require(flashChecks.size() == 2, "Expected two Forge heart flash checks");
      // The second check draws the previous health overlay. The first selects heart containers.
      hearts.instructions.insert(flashChecks.get(1), hook("flashHearts", "(Z)Z"));
   }

   private static void patchLiving(ClassNode type) {
      MethodNode swing = method(type, "getSwingProgress", "func_77040_d", "(" + LIVING + "F)F");
      redirect(swing, onlyCall(swing, "net/minecraft/entity/EntityLivingBase", "getSwingProgress", "func_70678_g", "(F)F"),
         "swing", "(" + LIVING + "F)F");
      MethodNode brightness = method(type, "setBrightness", "func_177092_a", "(" + LIVING + "FZ)Z");
      brightness.instructions.insert(constant(brightness, 0.3F), hook("hitAlpha", "(F)F"));
   }

   private static void patchArmor(ClassNode type) {
      MethodNode combine = method(type, "shouldCombineTextures", "func_177142_b", "()Z");
      AbstractInsnNode result = combine.instructions.getLast();
      while (result != null && result.getOpcode() < 0) {
         result = result.getPrevious();
      }
      require(result != null && result.getOpcode() == IRETURN, "Expected armor texture flag");
      combine.instructions.insertBefore(result, hook("combineArmor", "(Z)Z"));
   }

   private static void patchGlint(ClassNode type) {
      MethodNode glint = method(type, "renderEffect", "func_180451_a", "(" + MODEL + ")V");
      List<MethodInsnNode> rotations = calls(glint, GL, "rotate", "func_179114_b", "(FFFF)V", 2);
      glint.instructions.insertBefore(rotations.get(0), new InsnNode(ICONST_0));
      glint.instructions.insertBefore(rotations.get(1), new InsnNode(ICONST_1));
      for (MethodInsnNode rotation : rotations) {
         redirect(glint, rotation, "glintRotation", "(FFFFZ)V");
      }
      List<MethodInsnNode> translations = calls(glint, GL, "translate", "func_179109_b", "(FFF)V", 2);
      redirect(glint, translations.get(1), "glintSecondTranslation", "(FFF)V");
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

   private static MethodInsnNode onlyCall(MethodNode method, String owner, String mcp, String srg, String descriptor) {
      return calls(method, owner, mcp, srg, descriptor, 1).get(0);
   }

   private static List<MethodInsnNode> calls(MethodNode method, String owner, String mcp, String srg, String descriptor, int expected) {
      List<MethodInsnNode> calls = new ArrayList<>();
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode) node;
            if ((owner == null || owner.equals(call.owner)) && matches(call.name, mcp, srg) && call.desc.equals(descriptor)) {
               calls.add(call);
            }
         }
      }
      require(calls.size() == expected, "Unexpected number of " + mcp + " calls in " + method.name);
      return calls;
   }

   private static LdcInsnNode constant(MethodNode method, float value) {
      LdcInsnNode result = null;
      for (AbstractInsnNode node : method.instructions.toArray()) {
         if (node instanceof LdcInsnNode && Float.valueOf(value).equals(((LdcInsnNode) node).cst)) {
            require(result == null, "Repeated constant " + value + " in " + method.name);
            result = (LdcInsnNode) node;
         }
      }
      require(result != null, "Missing constant " + value + " in " + method.name);
      return result;
   }

   private static AbstractInsnNode previousInstruction(AbstractInsnNode node) {
      do {
         node = node.getPrevious();
      } while (node != null && node.getOpcode() < 0);
      require(node != null, "Missing instruction before call");
      return node;
   }

   private static void redirect(MethodNode method, MethodInsnNode original, String name, String descriptor) {
      method.instructions.set(original, hook(name, descriptor));
   }

   private static MethodInsnNode hook(String name, String descriptor) {
      return new MethodInsnNode(INVOKESTATIC, HOOKS, name, descriptor, false);
   }

   private static void guard(MethodNode method, AbstractInsnNode... instructions) {
      InsnList guard = new InsnList();
      for (AbstractInsnNode instruction : instructions) {
         guard.add(instruction);
      }
      LabelNode vanilla = new LabelNode();
      guard.add(new JumpInsnNode(IFEQ, vanilla));
      guard.add(new InsnNode(RETURN));
      guard.add(vanilla);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      method.instructions.insert(guard);
   }

   private static void require(boolean condition, String message) {
      if (!condition) {
         throw new IllegalStateException(message);
      }
   }
}
