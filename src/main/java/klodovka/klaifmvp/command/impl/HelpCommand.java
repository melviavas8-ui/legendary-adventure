package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class HelpCommand extends Command {

    private final CommandManager manager;

    private void displayCommand(String var1, String[] values, BracketType bracketType, int var4, int var5) {
        String prefix = this.manager.getPrefix();
        MutableComponent text = ChatMessages.gradient(prefix + var1, var4, var5);
        MutableComponent text2 = ChatMessages.gray(bracketType.open);
        for (int index = 0; index < values.length; index++) {
            text2.append(ChatMessages.gray(values[index]));
            if (index < values.length - 1) {
                text2.append(ChatMessages.gray(" ¦ "));
            }
        }
        text2.append(ChatMessages.gray(bracketType.close));
        ChatMessages.addText(Component.empty().append(text).append(ChatMessages.gray(" ")).append(text2));
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            int accent = AccentColors.getAccent();
            int var3 = Colors.lerp(accent, -10658467, 0.42F);
            CommandInfo[] commandInfos = new CommandInfo[] { 
                new CommandInfo("config", new String[] { 
                "clear", "dir", "list", "load", "remove", "save", "reset", "share [name]", 
                "setup <code>" }, BracketType.PARENTHESES, "cfg"), new CommandInfo("friend", new String[] { "add", "clear", "list", "remove" }, BracketType.PARENTHESES, "fr"), new CommandInfo("macros", new String[] { "add", "clear", "list", "remove" }, BracketType.PARENTHESES, "mac"), new CommandInfo("bind", new String[] { "add", "clear", "list", "remove" }, BracketType.PARENTHESES), new CommandInfo("gps", new String[] { "<x> <z>", "remove" }, BracketType.SQUARE), new CommandInfo("way", new String[] { "add <x> <y> <z> <название>", "remove <название>", "clear", "list" }, BracketType.SQUARE), new CommandInfo("prefix", new String[] { "<prefix>" }, BracketType.ANGLE), new CommandInfo("rct", new String[0], BracketType.NONE), 
                new CommandInfo("search", new String[] { "[item]" }, BracketType.SQUARE, "ah"), new CommandInfo("help", new String[] { "<command>" }, BracketType.SQUARE) };
            for (CommandInfo commandInfo : commandInfos) {
                this.displayCommand(commandInfo.name, commandInfo.subcommands, commandInfo.bracketType, accent, var3);
                if (commandInfo.alias != null) {
                    this.displayAlias(commandInfo.alias, commandInfo.name, accent, var3);
                }
            }
            return 1;
        });
    }

    public HelpCommand(CommandManager manager) {
        super("help", "Shows all available commands");
        this.manager = manager;
    }

    private void displayAlias(String var1, String var2, int var3, int var4) {
        String prefix = this.manager.getPrefix();
        MutableComponent text = ChatMessages.gradient(prefix + var1, var3, var4);
        MutableComponent text2 = ChatMessages.gray(" -> " + var2);
        ChatMessages.addText(Component.empty().append(text).append(text2));
    }

    static enum BracketType {

        PARENTHESES("(", ")"), SQUARE("[", "]"), ANGLE("<", ">"), NONE("", "");

        private final String close;

        private final String open;

        // $VF: synthetic field
        private BracketType(String open, String close) {
            this.open = open;
            this.close = close;
        }
    }

    static class CommandInfo {

        final String alias;

        final BracketType bracketType;

        final String name;

        final String[] subcommands;

        CommandInfo(String name, String[] subcommands, BracketType bracketType, String alias) {
            this.name = name;
            this.subcommands = subcommands;
            this.bracketType = bracketType;
            this.alias = alias;
        }

        CommandInfo(String name, String[] values, BracketType bracketType) {
            this(name, values, bracketType, null);
        }
    }
}
