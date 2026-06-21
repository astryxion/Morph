import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PatchMorphState
{
    public static void main(String[] args) throws IOException
    {
        if (args.length < 2)
        {
            System.err.println("Usage: PatchMorphState <input.class> <output.class>");
            System.exit(1);
        }

        Path input = Paths.get(args[0]);
        Path output = Paths.get(args[1]);
        byte[] patched = patch(Files.readAllBytes(input));
        Files.createDirectories(output.getParent());
        Files.write(output, patched);
        System.out.println("Patched parseTag in " + output);
    }

    private static byte[] patch(byte[] classBytes)
    {
        ClassNode cn = new ClassNode();
        new ClassReader(classBytes).accept(cn, 0);

        for (MethodNode mn : cn.methods)
        {
            if ("parseTag".equals(mn.name) && "(Lnet/minecraft/nbt/NBTTagCompound;)Ljava/lang/String;".equals(mn.desc))
            {
                patchParseTag(mn);
            }
        }

        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS)
        {
            @Override
            protected String getCommonSuperClass(String type1, String type2)
            {
                return "java/lang/Object";
            }
        };
        cn.accept(cw);
        return cw.toByteArray();
    }

    private static void patchParseTag(MethodNode mn)
    {
        for (AbstractInsnNode insn : mn.instructions.toArray())
        {
            if (insn instanceof TypeInsnNode)
            {
                TypeInsnNode typeInsn = (TypeInsnNode) insn;
                if (typeInsn.getOpcode() == Opcodes.CHECKCAST && "java/util/HashMap".equals(typeInsn.desc))
                {
                    typeInsn.desc = "java/util/Map";
                }
            }
            else if (insn instanceof MethodInsnNode)
            {
                MethodInsnNode methodInsn = (MethodInsnNode) insn;
                if ("java/util/HashMap".equals(methodInsn.owner))
                {
                    if ("entrySet".equals(methodInsn.name) && "()Ljava/util/Set;".equals(methodInsn.desc))
                    {
                        MethodInsnNode replacement = new MethodInsnNode(
                                Opcodes.INVOKEINTERFACE,
                                "java/util/Map",
                                "entrySet",
                                "()Ljava/util/Set;",
                                true);
                        mn.instructions.insert(methodInsn, replacement);
                        mn.instructions.remove(methodInsn);
                    }
                    else if ("get".equals(methodInsn.name) && "(Ljava/lang/Object;)Ljava/lang/Object;".equals(methodInsn.desc))
                    {
                        MethodInsnNode replacement = new MethodInsnNode(
                                Opcodes.INVOKEINTERFACE,
                                "java/util/Map",
                                "get",
                                "(Ljava/lang/Object;)Ljava/lang/Object;",
                                true);
                        mn.instructions.insert(methodInsn, replacement);
                        mn.instructions.remove(methodInsn);
                    }
                }
            }
        }
    }
}
