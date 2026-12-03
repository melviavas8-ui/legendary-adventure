package klodovka.klaifmvp.chat;

import lombok.Generated;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class ChatMessages {

    public static MutableComponent red(String var0) {
        return Component.literal(var0).withStyle(Style.EMPTY.withColor(16733525));
    }

    public static HoverEvent showTextHover(String var0) {
        return new ShowText(Component.literal(var0).withStyle(Style.EMPTY.withColor(16733525)));
    }

    public static void addText(Component text) {
        if (!UnhookState.isActive()) {
            Minecraft client = MinecraftAccess.mc;
            if (!client.isSameThread()) {
                client.execute(() -> addText(text));
            } else {
                if (client.gui != null && client.gui.hud != null && client.gui.hud.getChat() != null) {
                    client.gui.hud.getChat().addClientSystemMessage(wrapWithPrefix(text));
                }
            }
        }
    }

    public static void success(String var0) {
        addText(gray(var0));
    }

    public static MutableComponent wrapWithPrefix(Component text) {
        MutableComponent text2 = Component.empty();
        int accent = AccentColors.getAccent();
        int var3 = Colors.lerp(accent, -10658467, 0.42F);
        String var4 = "Daamky Client";
        for (int index = 0; index < var4.length(); index++) {
            float var6 = (float) index / (var4.length() - 1);
            int var7 = Colors.lerp(accent, var3, var6);
            text2.append(Component.literal(String.valueOf(var4.charAt(index)))
                .withStyle(Style.EMPTY.withColor(var7 & 16777215)
                .withBold(true)));
        }
        text2.append(Component.literal(" ⇨ ").withStyle(Style.EMPTY.withColor(8947848)));
        if (text != null) {
            text2.append(text);
        }
        return text2;
    }

    public static void info(String var0) {
        addText(gray(var0));
    }

    public static void error(String var0) {
        addText(red(var0));
    }

    public static MutableComponent gray(String var0) {
        return Component.literal(var0).withStyle(Style.EMPTY.withColor(11184810));
    }

    public static void usage(String var0) {
        addText(gray(var0));
    }

    @Generated
    private ChatMessages() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static MutableComponent white(String var0) {
        return Component.literal(var0).withStyle(Style.EMPTY.withColor(16777215));
    }

    public static MutableComponent green(String var0) {
        return Component.literal(var0).withStyle(Style.EMPTY.withColor(5635925));
    }

    public static void send(String var0) {
        addText(var0);
    }

    public static ClickEvent runCommandClick(String var0) {
        return new RunCommand(var0);
    }

    public static void invalidArgs(String var0) {
        String var1 = CommandManager.INSTANCE != null ? CommandManager.INSTANCE.getPrefix() : ".";
        addText(red("Неверно указаны аргументы - \"" + var0 + "\""));
        addText(red("Для помощи - " + var1 + "help"));
    }

    public static void print(String var0) {
        addText(var0);
    }

    public static void addText(String var0) {
        addText(white(var0));
    }

    public static MutableComponent gradient(String var0, int var1, int var2) {
        MutableComponent text = Component.empty();
        int var4 = var0.length();
        for (int index = 0; index < var4; index++) {
            float var6 = var4 <= 1 ? 0.0F : (float) index / (var4 - 1);
            int var7 = Colors.lerp(var1, var2, var6);
            text.append(Component.literal(String.valueOf(var0.charAt(index)))
                .withStyle(Style.EMPTY.withColor(var7 & 16777215)
                .withBold(true)));
        }
        return text;
    }
}
