package dev.reflash.client;

import com.relapzz.momenton.format.UiStateCodec;
import com.relapzz.momenton.mixin.client.ChatScreenAccessor;
import com.relapzz.momenton.playback.OfflineConnection;
import net.minecraft.class_310;
import net.minecraft.class_408;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_490;

/** Tracks the screen installed by playback, including replacements installed by client mods. */
public final class ReplayScreenState {
    private static class_437 recordedScreen;
    private static int recordedKind;

    private ReplayScreenState() {}

    public static boolean apply(class_310 client, int screenKind, String chatDraft) {
        class_437 current = client.field_1755;
        if (client.field_1724 == null) return false;

        boolean owned = current != null && current == recordedScreen;
        if (current != null && !owned && !(current instanceof class_465) && !(current instanceof class_408)) {
            return false;
        }

        switch (screenKind) {
            case UiStateCodec.SCREEN_OWN_INVENTORY -> {
                if (!(current instanceof class_490) && !(owned && recordedKind == screenKind)) {
                    close(client, current);
                    open(client, new class_490(client.field_1724), screenKind);
                }
            }
            case UiStateCodec.SCREEN_CHAT -> {
                if (current instanceof class_408 chat) {
                    var input = ((ChatScreenAccessor)chat).getChatField();
                    if (!input.method_1882().equals(chatDraft)) input.method_1852(chatDraft);
                } else if (!(owned && recordedKind == screenKind)) {
                    close(client, current);
                    open(client, new class_408(chatDraft, false), screenKind);
                }
            }
            case UiStateCodec.SCREEN_CONTAINER, UiStateCodec.SCREEN_OTHER -> {
                // Packet-driven screens are already installed by the connection.
                // Close the old inventory or chat when this transition replaces it.
                if (current instanceof class_490 || current instanceof class_408
                    || owned && (recordedKind == UiStateCodec.SCREEN_OWN_INVENTORY
                        || recordedKind == UiStateCodec.SCREEN_CHAT)) {
                    close(client, current);
                } else if (!owned && screenKind == UiStateCodec.SCREEN_OTHER) {
                    close(client, current);
                }
            }
            default -> close(client, current);
        }
        return true;
    }

    public static void applyPacket(OfflineConnection connection, byte[] payload, class_310 client) {
        var previousScreen = client.field_1755;
        var previousPlayer = client.field_1724;
        connection.apply(payload);
        var nextScreen = client.field_1755;
        if (nextScreen == previousScreen) return;
        if (nextScreen != null && previousPlayer != null && client.field_1724 == previousPlayer) {
            recordedScreen = nextScreen;
            recordedKind = UiStateCodec.SCREEN_CONTAINER;
        } else if (previousScreen == recordedScreen) {
            recordedScreen = null;
        }
    }

    public static void reset() {
        var screen = recordedScreen;
        recordedScreen = null;
        if (screen == null) return;
        var client = class_310.method_1551();
        if (client != null && client.field_1755 == screen) close(client, screen);
    }

    private static void open(class_310 client, class_437 screen, int kind) {
        client.method_1507(screen);
        recordedScreen = client.field_1755;
        recordedKind = kind;
    }

    private static void close(class_310 client, class_437 screen) {
        if (screen == recordedScreen) recordedScreen = null;
        if (screen instanceof class_465 && client.field_1724 != null) client.field_1724.method_3137();
        else if (screen != null) client.method_1507(null);
    }
}
