package klodovka.klaifmvp.module.impl.misc;

import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.staff.StaffListTracker;
import klodovka.klaifmvp.staff.StaffListTracker.Entity;
import klodovka.klaifmvp.staff.StaffListTracker.Entry;
import klodovka.klaifmvp.staff.StaffListTracker.Player;
import klodovka.klaifmvp.staff.StaffListTracker.Team;
import klodovka.klaifmvp.staff.StaffVisibilityTracker.Finding;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Chat;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class StaffCheckerRWModule extends Module {

    private ClientPacketListener connection;

    private final StaffListTracker tracker = new StaffListTracker();

    private ClientLevel level;

    private int scanTicks;

    @Override
    public void onDisable() {
        this.clear();
    }

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    @Override
    public void onEnable() {
        this.clear();
    }

    public List<Finding> findings() {
        return this.entries()
            .stream()
            .map(entry -> new Finding(
            UUID.nameUUIDFromBytes(("OfflinePlayer:" + entry.name()).getBytes(StandardCharsets.UTF_8)), 
            entry.name(), 
            entry.rank(), 
            entry.statusLabel(), 
            entry.sources()
            .toString()))
            .toList();
    }

    public Path exportDiagnostics() throws IOException {
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("logs/daamky-staff-search.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, new GsonBuilder().setPrettyPrinting()
            .create()
            .toJson(Map.of("implementation", "Daamky-adapted", "entries", this.entries())), StandardCharsets.UTF_8);
        return path.toAbsolutePath();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.isEnabled()) {
            Minecraft client = event.getClient();
            if (this.session(client) && this.scanTicks++ % 10 == 0) {
                HashSet<String> set = new HashSet();
                for (PlayerInfo playerInfo : this.connection.getListedOnlinePlayers()) {
                    set.add(playerInfo.getProfile().name().toLowerCase(Locale.ROOT));
                }
                ArrayList<Player> players = new ArrayList();
                Scoreboard scoreboard = this.level.getScoreboard();
                for (PlayerInfo playerInfo2 : this.connection.getOnlinePlayers()) {
                    String name = playerInfo2.getProfile().name();
                    PlayerTeam team = playerInfo2.getTeam();
                    PlayerTeam playersTeam = scoreboard.getPlayersTeam(name);
                    players.add(new Player(
                        name, 
                        playerInfo2.getTabListDisplayName() == null ? "" : playerInfo2.getTabListDisplayName()
                        .getString(), 
                        label(team), 
                        label(playersTeam), 
                        set.contains(name.toLowerCase(Locale.ROOT)), 
                        playerInfo2.getGameMode() == GameType.SPECTATOR));
                }
                ArrayList<Team> teams = new ArrayList();
                for (PlayerTeam playerTeam : scoreboard.getPlayerTeams()) {
                    teams.add(new Team(label(playerTeam), List.copyOf(playerTeam.getPlayers())));
                }
                ArrayList<Entity> entities = new ArrayList();
                for (AbstractClientPlayer player : this.level.players()) {
                    if (player != client.player) {
                        entities.add(new Entity(player.getGameProfile()
                            .name(), label(player.getTeam()), player.isSpectator(), client.player.distanceTo(player)));
                    }
                }
                this.tracker.update(players, teams, entities, client.player.getGameProfile().name(), reallyWorld(client), now());
            }
        }
    }

    private static String label(PlayerTeam playerTeam) {
        return playerTeam == null ? "" : playerTeam.getPlayerPrefix().getString();
    }

    private static boolean reallyWorld(Minecraft client) {
        ServerData currentServer = client.getCurrentServer();
        if (currentServer == null) {
            return false;
        } else {
            String var2 = currentServer.ip.toLowerCase(Locale.ROOT);
            return var2.contains("reallyworld") || var2.contains("reallyplay");
        }
    }

    public List<Entry> entries() {
        Minecraft client = Minecraft.getInstance();
        return this.isEnabled() && 
            this.connection == client.getConnection() && 
            this.level == client.level ? this.tracker.entries() : List.of();
    }

    private void observeChat(String var1, String name) {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && this.session(client)) {
            this.tracker.observeChat(var1, name, reallyWorld(client), now());
        }
    }

    public StaffCheckerRWModule() {
        super("StaffCheckerRW", "Проверка стаффа: таб, команды, сущности и недавние сообщения", ModuleCategory.MISC, -1);
        ClientReceiveMessageEvents.GAME.register((Game) (text, var2) -> {
            if (!var2) {
                this.observeChat(text.getString(), null);
            }
        });
        ClientReceiveMessageEvents.CHAT.register((Chat) (text2, playerChatMessage, gameProfile, bound, instant) -> this.observeChat(text2.getString(), gameProfile == null ? null : gameProfile.name()));
        ClientPlayConnectionEvents.DISCONNECT.register((Disconnect) (clientPacketListener, client) -> {
            if (clientPacketListener == this.connection) {
                this.clear();
            }
        });
    }

    private void clear() {
        this.tracker.clear();
        this.connection = null;
        this.level = null;
        this.scanTicks = 0;
    }

    private boolean session(Minecraft client) {
        if (client.player != null && client.level != null && client.getConnection() != null) {
            if (this.connection != client.getConnection() || this.level != client.level) {
                this.clear();
                this.connection = client.getConnection();
                this.level = client.level;
            }
            return true;
        } else {
            this.clear();
            return false;
        }
    }
}
