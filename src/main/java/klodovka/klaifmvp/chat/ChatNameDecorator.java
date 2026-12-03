package klodovka.klaifmvp.chat;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription.PlayerSprite;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.component.ResolvableProfile;

public final class ChatNameDecorator {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]+");

    private static void appendRange(MutableComponent text, StringBuilder textBuilder, List<Style> styles, int var3, int var4) {
        while (var3 < var4) {
            Style style = (Style) styles.get(var3);
            int var6 = var3 + 1;
            while (var6 < var4 && style.equals(styles.get(var6))) {
                var6++;
            }
            text.append(Component.literal(textBuilder.substring(var3, var6)).withStyle(style));
            var3 = var6;
        }
    }

    public static Component decorate(Component text, Function<String, GameProfile> function, boolean var2, boolean var3) {
        return decorate(text, function, null, var2, var3);
    }

    public static Component decorate(
        Component text, 
        Function<String, GameProfile> function, 
        GameProfile gameProfile, 
        boolean var3, 
        boolean var4) {
        if (!var3 && !var4) {
            return text;
        } else {
            Sender sender2 = sender(text.getString(), function, gameProfile);
            if (sender2 == null) {
                return text;
            } else {
                StringBuilder textBuilder = new StringBuilder();
                ArrayList list = new ArrayList();
                text.visit((style, var3x) -> {
                    textBuilder.append(var3x);
                    for (int index = 0; index < var3x.length(); index++) {
                        list.add(style);
                    }
                    return Optional.empty();
                }, Style.EMPTY);
                MutableComponent text2 = Component.empty();
                if (var4) {
                    Style style2 = Style.EMPTY.withColor(16777045)
                        .withClickEvent(LocalCommandClick.create(sender2.profile()
                        .name()))
                        .withHoverEvent(new ShowText(Component.literal("Открыть инвентарь игрока")));
                    text2.append(Component.literal("[Invsee]").withStyle(style2));
                    text2.append(Component.literal(" ").withStyle(Style.EMPTY));
                }
                int var12 = Math.max(0, sender2.nameStart());
                appendRange(text2, textBuilder, list, 0, var12);
                if (var3 && sender2.nameStart() >= 0) {
                    GameProfile gameProfile2 = (GameProfile) function.apply(sender2.profile().name());
                    if (gameProfile2 == null || !gameProfile2.id().equals(sender2.profile().id())) {
                        gameProfile2 = sender2.profile();
                    }
                    Style style3 = Style.EMPTY.withColor(16777215)
                        .withFont(new PlayerSprite(ResolvableProfile.createResolved(gameProfile2), true))
                        .withBold(false)
                        .withItalic(false)
                        .withObfuscated(false);
                    text2.append(Component.literal("￼").withStyle(style3));
                    text2.append(Component.literal(" ").withStyle(Style.EMPTY));
                }
                appendRange(text2, textBuilder, list, var12, textBuilder.length());
                return text2;
            }
        }
    }

    private static boolean validName(String var0) {
        return var0 != null && var0.length() <= 16 && NAME.matcher(var0).matches();
    }

    private ChatNameDecorator() {
    }

    public static Sender sender(String var0, Function<String, GameProfile> function, GameProfile gameProfile) {
        if (gameProfile != null && !validName(gameProfile.name())) {
            return null;
        } else {
            int var3 = -1;
            for (int index = 0; index < var0.length(); index++) {
                char var5 = var0.charAt(index);
                if (var5 == 187 || var5 == '>' || var5 == ':') {
                    var3 = index;
                    break;
                }
            }
            if (var3 < 0) {
                return gameProfile == null ? null : new Sender(gameProfile, -1);
            } else {
                Matcher matcher = NAME.matcher(var0.substring(0, var3));
                Sender sender = null;
                while (matcher.find()) {
                    String var6 = matcher.group();
                    if (!validName(var6)) {
                        if (gameProfile == null) {
                            sender = null;
                        }
                    } else {
                        GameProfile gameProfile2 = gameProfile != null ? (gameProfile.name()
                            .equalsIgnoreCase(var6) ? gameProfile : null) : (GameProfile) function.apply(var6);
                        if (gameProfile2 != null && validName(gameProfile2.name()) && gameProfile2.name().equalsIgnoreCase(var6)) {
                            sender = new Sender(gameProfile2, matcher.start());
                        } else if (gameProfile == null) {
                            sender = null;
                        }
                    }
                }
                return sender != null ? sender : (gameProfile == null ? null : new Sender(gameProfile, -1));
            }
        }
    }

    public record Sender(GameProfile profile, int nameStart) {
    }
}
