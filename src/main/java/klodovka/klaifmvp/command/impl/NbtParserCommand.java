package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.util.NbtCapture;
import net.minecraft.client.Minecraft;

public final class NbtParserCommand extends Command {

    private final NbtCapture parser = NbtCapture.INSTANCE;

    private int captureNow() {
        Minecraft client = Minecraft.getInstance();
        if (!this.parser.captureNow(client)) {
            ChatMessages.error(this.parser.getLastError());
            return 0;
        } else {
            ChatMessages.success("Current container captured  •  Snapshot " + this.parser.getSnapshotCount());
            return 1;
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.showStatus());
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("start").executes(commandContext2 -> this.start()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("stop").executes(commandContext3 -> this.stop()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("now").executes(commandContext4 -> this.captureNow()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext5 -> this.clear()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("status").executes(commandContext6 -> this.showStatus()));
    }

    private int start() {
        Minecraft client = Minecraft.getInstance();
        if (!this.parser.start(client)) {
            ChatMessages.error(this.parser.getLastError());
            return 0;
        } else {
            ChatMessages.success("NBT parser started  •  Open the required auction screens");
            ChatMessages.info("Log: " + this.displayPath(client));
            return 1;
        }
    }

    private int stop() {
        Minecraft client = Minecraft.getInstance();
        if (!this.parser.stop(client)) {
            ChatMessages.error(this.parser.getLastError());
            return 0;
        } else {
            ChatMessages.success("NBT parser stopped  •  Snapshots: " + this.parser.getSnapshotCount());
            ChatMessages.info("Send this file: " + this.displayPath(client));
            return 1;
        }
    }

    private int clear() {
        Minecraft client = Minecraft.getInstance();
        if (!this.parser.clear(client)) {
            ChatMessages.error(this.parser.getLastError());
            return 0;
        } else {
            ChatMessages.success("NBT parser log cleared");
            return 1;
        }
    }

    private String displayPath(Minecraft client) {
        Path path = client.gameDirectory.toPath().toAbsolutePath().normalize();
        Path path2 = this.parser.getOutputPath(client).toAbsolutePath().normalize();
        try {
            return path.relativize(path2).toString();
        } catch (IllegalArgumentException failure) {
            return path2.toString();
        }
    }

    public NbtParserCommand() {
        super("nbtparser", "Dumps container layouts and complete item NBT", ":mag:");
    }

    private int showStatus() {
        Minecraft client = Minecraft.getInstance();
        ChatMessages.addText("NBT parser");
        ChatMessages.info("State: " + (this.parser.isCapturing() ? "recording" : "stopped") + "  •  Snapshots: " + this.parser.getSnapshotCount());
        ChatMessages.info("Log: " + this.displayPath(client));
        ChatMessages.info("nbtparser start  •  stop  •  now  •  clear  •  status");
        return 1;
    }
}
