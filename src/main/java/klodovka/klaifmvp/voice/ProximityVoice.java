package klodovka.klaifmvp.voice;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.input.InputState;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.util.UnhookState;
import klodovka.klaifmvp.voice.VoiceSession.State;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ProximityVoice {

    public static final float RANGE = 16.0F;

    private static String lastError = "";

    private static int heldCode = -1;

    private static String realm;

    private static volatile VoiceSession session;

    private static long nextNotice;

    private static UUID player;

    private static Object world;

    public static void clear() {
        VoiceSession voiceSession = session;
        session = null;
        if (voiceSession != null) {
            voiceSession.close();
        }
        world = null;
        realm = null;
        player = null;
        lastError = "";
        heldCode = -1;
    }

    public static void showDiagnostics() {
        VoiceSession voiceSession = session;
        ChatMessages.addText(Component.literal("Голосовой чат: " + (voiceSession == null ? "нет подключения — включи голосовой чат и зайди на сервер." : voiceSession.diagnostics())));
    }

    static float attenuation(double var0) {
        return (float) Math.clamp(1.0 - var0 / 16.0, 0.0, 1.0);
    }

    private ProximityVoice() {
    }

    public static void tick(GlobalsModule globalsModule) {
        Minecraft client = Minecraft.getInstance();
        if (GlobalsModule.isVoiceEnabled() && 
            client.player != null && 
            client.level != null && 
            client.getCurrentServer() != null && 
            client.player.isAlive() && 
            !client.player.isSpectator() && 
            !UnhookState.isActive()) {
            if (world != client.level || !client.player.getUUID().equals(player)) {
                clear();
                world = client.level;
                player = client.player.getUUID();
                String var2 = client.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT);
                if (var2.endsWith(":25565")) {
                    var2 = var2.substring(0, var2.length() - 6);
                }
                realm = hash(var2 + "\n" + client.level.dimension());
            }
            LinkedHashMap<UUID, Float> map = new LinkedHashMap();
            float var3 = globalsModule.voiceVolume.getValue().floatValue() / 100.0F;
            SpeakerDevice.select(client.options.soundDevice().get());
            client.level.players()
                .stream()
                .filter(player2 -> player2 != client.player && 
                player2.isAlive() && 
                !player2.isSpectator() && 
                client.player.distanceToSqr(player2) < 256.0)
                .sorted(Comparator.comparingDouble(client.player::distanceToSqr))
                .limit(64L)
                .forEach(player3 -> map.put(player3.getUUID(), attenuation(Math.sqrt(client.player.distanceToSqr(player3))) * var3));
            int var4 = globalsModule.voiceBind.getValue();
            boolean var5 = client.gui.screen() == null && !ClickGuiManager.isOpen() && client.isWindowActive();
            if (!var5 || heldCode != var4) {
                heldCode = -1;
            }
            boolean talk = var5 && 
                globalsModule.voiceBind.isBound() && 
                (heldCode == var4 || 
                (BindSetting.isMouse(var4) ? InputState.isMouseButtonDown(BindSetting.rawButton(var4)) : InputState.isKeyDown(var4)));
            State state = new State(
                player, 
                realm, 
                client.player.getX(), 
                client.player.getEyeY(), 
                client.player.getZ(), 
                Map.copyOf(map), 
                talk, 
                globalsModule.ircMicrophone.getValue(), 
                System.nanoTime());
            if (session == null) {
                session = new VoiceSession(state);
                session.start();
            } else {
                session.update(state);
            }
            session.microphoneBoost(globalsModule.voiceMicrophoneBoost.getValue().floatValue());
            String lastError2 = session.error();
            if (talk && !lastError2.isEmpty() && !lastError2.equals(lastError) && System.nanoTime() > nextNotice) {
                lastError = lastError2;
                nextNotice = System.nanoTime() + 10000000000L;
                ChatMessages.addText(Component.literal("Голосовой чат: " + lastError2));
            }
            if (lastError2.isEmpty()) {
                lastError = "";
            }
        } else {
            clear();
        }
    }

    // $VF: Removed empty exception range
    private static String hash(String var0) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(var0.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static boolean isSpeaking(UUID uUID) {
        VoiceSession voiceSession = session;
        return GlobalsModule.isVoiceEnabled() && voiceSession != null && voiceSession.speaking(uUID);
    }

    public static boolean handleInput(GlobalsModule globalsModule, int heldCode2, int var2) {
        if (var2 == 0 && heldCode == heldCode2) {
            heldCode = -1;
            return true;
        } else if (GlobalsModule.isVoiceEnabled() && globalsModule.voiceBind.isBound() && globalsModule.voiceBind.getValue() == heldCode2) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.gui.screen() == null && !ClickGuiManager.isOpen() && client.isWindowActive()) {
                if (var2 == 1) {
                    heldCode = heldCode2;
                }
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
