package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.profile.UserProfile;
import net.minecraft.client.Minecraft;

public final class ReportCommand extends Command {

    private static final long COOLDOWN_MS = 300000L;

    private static final String WEBHOOK_URL = "https://discord.com/api/webhooks/1548795792821723187/X9TY_NRbtK__lSk3uHpbBpmjGZ3iF03fy5lcIV1Q7kOLZ7MXm-G-P7WBOZXXkFTotsBb";

    private static final long CONFIRM_WINDOW_MS = 30000L;

    private String pendingText;

    private long lastReportAt;

    private long pendingAt;

    private static String escapeJson(String var0) {
        StringBuilder textBuilder = new StringBuilder("\"");
        for (int index = 0; index < var0.length(); index++) {
            char var3 = var0.charAt(index);
            switch(var3) {
                case '\t':
                    textBuilder.append("\\t");
                    break;
                case '\n':
                    textBuilder.append("\\n");
                    break;
                case '\r':
                    textBuilder.append("\\r");
                    break;
                case '"':
                    textBuilder.append("\\\"");
                    break;
                case '\\':
                    textBuilder.append("\\\\");
                    break;
                default:
                    textBuilder.append(var3);
            }
        }
        return textBuilder.append('"').toString();
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.addText(ChatMessages.gray("Использование: .report <текст репорта>"));
            return 1;
        });
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("text", StringArgumentType.greedyString())
            .executes(commandContext2 -> {
            String string = StringArgumentType.getString(commandContext2, "text");
            return this.execute(string);
        }));
    }

    private int execute(String pendingText) {
        long lastReportAt = System.currentTimeMillis();
        if (this.lastReportAt != 0L && lastReportAt - this.lastReportAt < 300000L) {
            long var10 = (300000L - (lastReportAt - this.lastReportAt)) / 1000L;
            long var11 = var10 / 60L;
            long var12 = var10 % 60L;
            ChatMessages.addText(ChatMessages.red("Подождите " + var11 + " мин. " + var12 + " сек. перед следующим репортом."));
            return 0;
        } else if (this.pendingText != null && this.pendingText.equals(pendingText) && lastReportAt - this.pendingAt <= 30000L) {
            this.pendingText = null;
            this.pendingAt = 0L;
            this.lastReportAt = lastReportAt;
            UserProfile userProfile = UserProfile.getInstance();
            String var5 = userProfile.username();
            String var6 = userProfile.uid();
            String var7 = userProfile.profile("role");
            String var8 = "НОВЫЙ РЕПОРТ <@&1508963983544156321> <@&1508964367323107428>\n\n**Login:** " + var5 + "\n**Uid:** " + var6 + "\n**Role:** " + var7 + "\n\n**Суть репорта:** " + pendingText;
            String var9 = "{\"content\":" + escapeJson(var8) + "}";
            ChatMessages.addText(ChatMessages.gray("Отправка репорта..."));
            CompletableFuture.runAsync(() -> {
                try {
                    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
                    HttpRequest httpRequest = HttpRequest.newBuilder()
                        .uri(URI.create("https://discord.com/api/webhooks/1548795792821723187/X9TY_NRbtK__lSk3uHpbBpmjGZ3iF03fy5lcIV1Q7kOLZ7MXm-G-P7WBOZXXkFTotsBb"))
                        .header("Content-Type", "application/json")
                        .POST(BodyPublishers.ofString(var9))
                        .build();
                    HttpResponse httpResponse = httpClient.send(httpRequest, BodyHandlers.ofString());
                    Minecraft client = Minecraft.getInstance();
                    if (httpResponse.statusCode() >= 200 && httpResponse.statusCode() < 300) {
                        client.execute(() -> ChatMessages.addText(ChatMessages.gray("✓ Репорт успешно отправлен.")));
                    } else {
                        client.execute(() -> ChatMessages.addText(ChatMessages.red("Ошибка отправки репорта: " + httpResponse.statusCode())));
                    }
                } catch (Exception failure) {
                    Minecraft client2 = Minecraft.getInstance();
                    client2.execute(() -> ChatMessages.addText(ChatMessages.red("Ошибка отправки: " + failure.getMessage())));
                }
            });
            return 1;
        } else {
            this.pendingText = pendingText;
            this.pendingAt = lastReportAt;
            ChatMessages.addText(ChatMessages.red("⚠ Вы уверены что хотите отправить репорт?"));
            ChatMessages.addText(ChatMessages.red("За ложные репорты — снятие подписки."));
            ChatMessages.addText(ChatMessages.gray("Для подтверждения отправьте команду повторно."));
            return 1;
        }
    }

    public ReportCommand() {
        super("report", "Sends a report to administrators");
    }
}
