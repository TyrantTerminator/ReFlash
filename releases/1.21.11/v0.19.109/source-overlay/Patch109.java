import java.nio.file.Files;
import java.nio.file.Path;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

public final class Patch109 implements Opcodes {
    private static final String CLIENT = "dev/reflash/client/";
    private static final String PLAYBACK = "com/relapzz/momenton/playback/";
    private static final String GAME = "Lnet/minecraft/class_310;";
    private static final String UI_STATE = "Lcom/relapzz/momenton/format/UiStateCodec$State;";
    private static final String LIST = "Ljava/util/List;";

    public static void main(String[] args) throws Exception {
        Path path = Path.of(args[0]);
        var node = new ClassNode();
        new ClassReader(Files.readAllBytes(path)).accept(node, 0);
        switch (node.name) {
            case CLIENT + "ReFlashMicQualityUI" -> {
                var click = method(node,"lambda$install$0");
                click.instructions.clear();
                click.tryCatchBlocks.clear();
                if (click.localVariables != null) click.localVariables.clear();
                click.instructions.add(new VarInsnNode(ALOAD,1));
                click.instructions.add(new MethodInsnNode(INVOKESTATIC, CLIENT+"BetaMicScreen","open","(Ljava/lang/Object;)V",false));
                click.instructions.add(new InsnNode(RETURN));
            }
            case CLIENT + "ReFlashAudioEngine63" -> {
                hook(node, "command", "world");
                redirect(method(node, "finish"), CLIENT + "ReFlashPreviewAudioSync", "totalDelayMs",
                    CLIENT + "ReplayAudioTiming", "desktopDelayMs");
            }
            case CLIENT + "ReFlashAudioWarp69" -> redirect(method(node, "prepare"), node.name, "warp",
                CLIENT + "ReplayAudioTiming", "warp");
            case CLIENT + "ReFlashSingleAudioMux" -> {
                var methods = node.methods.stream().filter(m -> m.name.equals("afterMux")).toList();
                if (methods.isEmpty()) throw new IllegalStateException("Missing World Replay audio mux");
                redirect(methods.getFirst(), CLIENT + "ReFlashAudioWarp69", "adjustDelay",
                    CLIENT + "ReplayAudioTiming", "adjustDelay");
            }
            case PLAYBACK + "UiStateDriver" -> replaceScreenPlayback(node);
            case PLAYBACK + "ReplaySession" -> synchronizeReplayScreens(node);
            case CLIENT + "ReFlashAudioMuxer" -> {
                hook(node,"command","direct");
                for (var op : method(node,"muxFiles").instructions.toArray()) {
                    if (op instanceof MethodInsnNode call && call.owner.equals("java/nio/file/Files") && call.name.equals("move")) {
                        var code = new InsnList();
                        code.add(new InsnNode(DUP));
                        code.add(new MethodInsnNode(INVOKESTATIC,CLIENT+"ExportVoiceResult","saved","(Ljava/nio/file/Path;)V",false));
                        method(node,"muxFiles").instructions.insert(op,code);
                    }
                }
            }
            case "com/relapzz/momenton/export/ExportFinisher" -> {
                var audio = method(node, "audio").instructions;
                for (var operation : audio.toArray()) {
                    if (operation instanceof MethodInsnNode call && call.name.equals("writeCommentary")) {
                        var context = new InsnList();
                        context.add(new VarInsnNode(ALOAD, 0));
                        context.add(new FieldInsnNode(GETFIELD, node.name, "settings",
                            "Lcom/relapzz/momenton/export/ExportSettings;"));
                        context.add(new VarInsnNode(ILOAD, 2));
                        context.add(new VarInsnNode(LLOAD, 3));
                        audio.insertBefore(operation, context);
                        call.owner = "com/relapzz/momenton/export/NativeMicTiming";
                        call.name = "write";
                        call.desc = "(Ljava/nio/file/Path;Ljava/util/List;Ljava/nio/file/Path;"
                            + "Lcom/relapzz/momenton/export/ExportSettings;IJ)V";
                    }
                }
                var body=method(node,"run").instructions;
                for (var op : body.toArray()) if (op instanceof MethodInsnNode call && call.name.equals("afterMux")) {
                    var code = new InsnList();
                    code.add(new VarInsnNode(ALOAD,0));
                    code.add(new FieldInsnNode(GETFIELD,node.name,"settings","Lcom/relapzz/momenton/export/ExportSettings;"));
                    code.add(new MethodInsnNode(INVOKEVIRTUAL,"com/relapzz/momenton/export/ExportSettings","output","()Ljava/nio/file/Path;",false));
                    code.add(new MethodInsnNode(INVOKESTATIC,CLIENT+"ExportVoiceResult","saved","(Ljava/nio/file/Path;)V",false));
                    body.insert(op,code);
                }
            }
            case "com/relapzz/momenton/export/FfmpegProcess" -> hook(node, "muxCommand", "replay");
            default -> updateVersion(node);
        }
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(path, writer.toByteArray());
    }

    private static void replaceScreenPlayback(ClassNode node) {
        var show = method(node, "showScreen");
        clear(show);
        var done = new LabelNode();
        show.instructions.add(new FieldInsnNode(GETSTATIC, node.name, "screenChanged", "Z"));
        show.instructions.add(new JumpInsnNode(IFEQ, done));
        show.instructions.add(new VarInsnNode(ALOAD, 0));
        show.instructions.add(new FieldInsnNode(GETSTATIC, node.name, "screen", "I"));
        show.instructions.add(new FieldInsnNode(GETSTATIC, node.name, "chatDraft", "Ljava/lang/String;"));
        show.instructions.add(new MethodInsnNode(INVOKESTATIC, CLIENT + "ReplayScreenState", "apply",
            "(Lnet/minecraft/class_310;ILjava/lang/String;)Z", false));
        show.instructions.add(new JumpInsnNode(IFEQ, done));
        show.instructions.add(new InsnNode(ICONST_0));
        show.instructions.add(new FieldInsnNode(PUTSTATIC, node.name, "screenChanged", "Z"));
        show.instructions.add(done);
        show.instructions.add(new FrameNode(F_SAME, 0, null, 0, null));
        show.instructions.add(new InsnNode(RETURN));
        node.methods.remove(method(node, "close"));
        var reset = method(node, "reset");
        reset.instructions.insert(new MethodInsnNode(INVOKESTATIC, CLIENT + "ReplayScreenState", "reset", "()V", false));

        // Reconcile screens on the replay clock, even if a modded screen interrupts player ticks.
        var sync = new MethodNode(ACC_STATIC, "syncRecordedScreen", "(" + GAME + ")V", null, null);
        var showCurrent = new LabelNode();
        sync.instructions.add(new FieldInsnNode(GETSTATIC, node.name, "pending", UI_STATE));
        sync.instructions.add(new VarInsnNode(ASTORE, 1));
        sync.instructions.add(new VarInsnNode(ALOAD, 1));
        sync.instructions.add(new JumpInsnNode(IFNULL, showCurrent));
        sync.instructions.add(new VarInsnNode(ALOAD, 1));
        sync.instructions.add(new MethodInsnNode(INVOKESTATIC, node.name, "takeScreen", "(" + UI_STATE + ")V", false));
        sync.instructions.add(showCurrent);
        sync.instructions.add(new FrameNode(F_APPEND, 1,
            new Object[]{"com/relapzz/momenton/format/UiStateCodec$State"}, 0, null));
        sync.instructions.add(new VarInsnNode(ALOAD, 0));
        sync.instructions.add(new MethodInsnNode(INVOKESTATIC, node.name, "showScreen", "(" + GAME + ")V", false));
        sync.instructions.add(new InsnNode(RETURN));
        node.methods.add(sync);
    }

    private static void synchronizeReplayScreens(ClassNode node) {
        var afterTick = method(node, "advanceUi").instructions;
        for (var operation : afterTick.toArray()) {
            if (operation.getOpcode() != RETURN) continue;
            var sync = new InsnList();
            sync.add(new VarInsnNode(ALOAD, 0));
            sync.add(new FieldInsnNode(GETFIELD, node.name, "client", GAME));
            sync.add(new MethodInsnNode(INVOKESTATIC, PLAYBACK + "UiStateDriver", "syncRecordedScreen",
                "(" + GAME + ")V", false));
            afterTick.insertBefore(operation, sync);
        }

        var apply = method(node, "apply").instructions;
        for (var operation : apply.toArray()) {
            if (!(operation instanceof MethodInsnNode call) || !call.owner.equals(PLAYBACK + "OfflineConnection")
                || !call.name.equals("apply") || !call.desc.equals("([B)V")) continue;
            var client = new InsnList();
            client.add(new VarInsnNode(ALOAD, 0));
            client.add(new FieldInsnNode(GETFIELD, node.name, "client", GAME));
            apply.insertBefore(call, client);
            call.setOpcode(INVOKESTATIC);
            call.owner = CLIENT + "ReplayScreenState";
            call.name = "applyPacket";
            call.desc = "(L" + PLAYBACK + "OfflineConnection;[B" + GAME + ")V";
        }
    }

    private static void clear(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
    }

    private static void redirect(MethodNode method, String owner, String name, String target, String replacement) {
        int matches = 0;
        for (var operation : method.instructions) {
            if (operation instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)) {
                call.owner = target;
                call.name = replacement;
                matches++;
            }
        }
        if (matches == 0) throw new IllegalArgumentException("Missing call to " + owner + "." + name);
    }

    private static void hook(ClassNode node, String method, String hook) {
        var body = method(node, method).instructions;
        for (var op : body.toArray()) {
            if (op.getOpcode() != ARETURN) continue;
            var args = new InsnList();
            String profile = "";
            if (hook.equals("direct")) {
                args.add(new VarInsnNode(ILOAD,4));
                args.add(new VarInsnNode(ILOAD,5));
                profile = "ZZ";
            } else if (hook.equals("replay")) {
                args.add(new VarInsnNode(ALOAD,2));
                profile = "Lcom/relapzz/momenton/export/FfmpegProcess$MuxAudio;";
            }
            args.add(new MethodInsnNode(INVOKESTATIC, CLIENT+"VoiceIsolation", hook,
                "("+LIST+profile+")"+LIST,false));
            body.insertBefore(op,args);
        }
    }
    private static void updateVersion(ClassNode node) {
        for (var method : node.methods) {
            for (var operation : method.instructions) {
                if (operation instanceof LdcInsnNode literal && literal.cst instanceof String value) {
                    literal.cst = switch (value) {
                        case "VIDEO MP4" -> "WINDOW MP4";
                        case "Your recording FPS can be lower than your export FPS."
                            -> "Window MP4 captures the game window as displayed.";
                        default -> value.replace("0.18.102", "0.19.109")
                            .replace("102 = build number", "109 = build number");
                    };
                }
            }
        }
    }

    private static MethodNode method(ClassNode node, String name) {
        return node.methods.stream().filter(method -> method.name.equals(name)).findFirst().orElseThrow();
    }
}
