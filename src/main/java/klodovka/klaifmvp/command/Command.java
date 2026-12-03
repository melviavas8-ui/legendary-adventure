package klodovka.klaifmvp.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;

public abstract class Command {

    private final String emoji;

    private final String name;

    private final String description;

    public Command(String name, String description) {
        this(name, description, ":small_blue_diamond:");
    }

    public List<String> aliases() {
        return List.of();
    }

    public abstract void build(LiteralArgumentBuilder<Object> literalArgumentBuilder);

    public Command(String name, String description, String emoji) {
        this.name = name;
        this.description = description;
        this.emoji = emoji;
    }

    public final String emoji() {
        return this.emoji;
    }

    public final String name() {
        return this.name;
    }

    public final String description() {
        return this.description;
    }
}
