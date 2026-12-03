package klodovka.klaifmvp.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.impl.BindCommand;
import klodovka.klaifmvp.command.impl.BlockEspCommand;
import klodovka.klaifmvp.command.impl.ConfigCommand;
import klodovka.klaifmvp.command.impl.FakePlayerCommand;
import klodovka.klaifmvp.command.impl.FriendCommand;
import klodovka.klaifmvp.command.impl.GpsCommand;
import klodovka.klaifmvp.command.impl.HelpCommand;
import klodovka.klaifmvp.command.impl.InvseeCommand;
import klodovka.klaifmvp.command.impl.IrcCommand;
import klodovka.klaifmvp.command.impl.MacroCommand;
import klodovka.klaifmvp.command.impl.NeuroCommand;
import klodovka.klaifmvp.command.impl.PartyCommand;
import klodovka.klaifmvp.command.impl.PrefixCommand;
import klodovka.klaifmvp.command.impl.ReconnectCommand;
import klodovka.klaifmvp.command.impl.ReportCommand;
import klodovka.klaifmvp.command.impl.SearchCommand;
import klodovka.klaifmvp.command.impl.StaffDebugCommand;
import klodovka.klaifmvp.command.impl.StreamerModeCommand;
import klodovka.klaifmvp.command.impl.TrollCommand;
import klodovka.klaifmvp.command.impl.WaypointCommand;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;

public final class CommandManager {

    private final CommandConfigStore store;

    private String prefix;

    private boolean initialized;

    private final List<Command> commands;

    public static final String DEFAULT_PREFIX = ".";

    public static final CommandManager INSTANCE = new CommandManager();

    private final Map<String, Macro> macros;

    private final CommandDispatcher<Object> dispatcher = new CommandDispatcher();

    private void send(Minecraft client, String message) {
        if (!this.handleChat(message)) {
            if (message.startsWith("/")) {
                client.player.connection.sendCommand(message.substring(1));
            } else {
                client.player.connection.sendChat(message);
            }
        }
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix == null || prefix.isBlank() ? "." : prefix.trim();
        this.store.save(this);
    }

    public Macro getMacro(String var1) {
        return this.macros.get(this.normalize(var1));
    }

    private void register(Command command) {
        this.registerLiteral(command.name(), command);
        for (String var3 : command.aliases()) {
            this.registerLiteral(var3, command);
        }
        this.commands.add(command);
        EventBus.subscribe(command);
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (event.getAction() == 1) {
            this.dispatchMacros(BindSetting.key(event.getKey()));
        }
    }

    public CommandDispatcher<Object> getDispatcher() {
        return this.dispatcher;
    }

    private void registerLiteral(String var1, Command command) {
        LiteralArgumentBuilder literalArgumentBuilder = LiteralArgumentBuilder.literal(var1);
        command.build(literalArgumentBuilder);
        this.dispatcher.register(literalArgumentBuilder);
    }

    public Collection<Macro> getMacros() {
        return Collections.unmodifiableCollection(this.macros.values());
    }

    private CommandManager() {
        this.commands = new ArrayList<>();
        this.macros = new LinkedHashMap<>();
        this.store = new CommandConfigStore();
        this.prefix = ".";
    }

    private String normalize(String var1) {
        return var1.toLowerCase(Locale.ROOT);
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (event.getAction() == 1) {
            this.dispatchMacros(BindSetting.mouse(event.getButton()));
        }
    }

    public void initialize() {
        if (this.initialized) {
            return;
        }
        List.<Command>of(
            new HelpCommand(this), 
            new PrefixCommand(this), 
            new BindCommand(), 
            new BlockEspCommand(), 
            new FriendCommand(), 
            new FakePlayerCommand(), 
            new NeuroCommand(), 
            new MacroCommand(this), 
            new GpsCommand(), 
            new WaypointCommand(), 
            new ConfigCommand(), 
            new ReconnectCommand(), 
            new IrcCommand(), 
            new PartyCommand(), 
            new ReportCommand(), 
            new SearchCommand(), 
            new InvseeCommand(), 
            new StaffDebugCommand(), 
            new StreamerModeCommand(), 
            new TrollCommand())
            .forEach(this::register);
        this.store.load(this);
        this.initialized = true;
    }

    private void dispatchMacros(int var1) {
        Minecraft client = MinecraftAccess.mc;
        if (client.player != null && client.gui.screen() == null) {
            for (Macro macro : this.macros.values()) {
                if (macro.bindCode() == var1) {
                    this.send(client, macro.text());
                }
            }
        }
    }

    public String getPrefix() {
        return this.prefix;
    }

    public boolean removeMacro(String var1) {
        boolean var2 = this.macros.remove(this.normalize(var1)) != null;
        if (var2) {
            this.store.save(this);
        }
        return var2;
    }

    public List<Command> getCommands() {
        return Collections.unmodifiableList(this.commands);
    }

    void loadState(String var1, List<Macro> macros) {
        this.prefix = var1 != null && !var1.isBlank() ? var1 : ".";
        this.macros.clear();
        for (Macro macro : macros) {
            this.macros.put(this.normalize(macro.name()), macro);
        }
    }

    public boolean handleChat(String message) {
        if (UnhookState.isActive() || !this.initialized || message == null || !message.startsWith(this.prefix)) {
            return false;
        }
        String command = message.substring(this.prefix.length()).trim();
        if (command.isEmpty()) {
            return false;
        }
        try {
            this.dispatcher.execute(command, new Object());
        } catch (Exception exception) {
            ChatMessages.addText(ChatMessages.red("Неверно указаны аргументы - \"" + message + "\""));
            ChatMessages.addText(ChatMessages.red("Для помощи - " + this.prefix + "help"));
        }
        return true;
    }

    public void putMacro(Macro macro) {
        this.macros.put(this.normalize(macro.name()), macro);
        this.store.save(this);
    }
}
