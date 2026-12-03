package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.ContainerActions;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.automation.ServerIdentity;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class ReconnectCommand extends Command implements MinecraftAccess {

    private static final long STEP_TIMEOUT_NS = 30000000000L;

    private Step step = Step.IDLE;

    private long hubReadySince;

    private static final int LITE_MODE_SLOT = 11;

    private long nextCompassAttempt;

    private long deadline;

    private long lastActionTick = -1L;

    private static final long HUB_SETTLE_NS = 500000000L;

    private int compassAttempts;

    private static final Pattern ANARCHY = Pattern.compile("(соло|дуо|трио|клан)\\s*лайт\\s*#\\s*(\\d{1,3})");

    private static final long COMPASS_RETRY_NS = 1000000000L;

    private Target target;

    private void transition(Step step) {
        this.step = step;
        this.deadline = System.nanoTime() + 30000000000L;
    }

    private static boolean isLiteMode(ItemStack stack) {
        if (!stack.is(Items.PLAYER_HEAD)) {
            return false;
        } else {
            String var1 = ServerAmounts.normalize(stack.getHoverName().getString());
            return var1.contains("лайт");
        }
    }

    private static boolean isCategory(ItemStack stack, String var1) {
        String var2 = ServerAmounts.normalize(stack.getHoverName().getString()).replace(" ", "");
        return var2.contains(var1 + "лайт") && !var2.contains("#");
    }

    private static boolean isLiteSlot(AbstractContainerMenu abstractContainerMenu) {
        if (!abstractContainerMenu.isValidSlotIndex(11)) {
            return false;
        } else {
            ItemStack item = abstractContainerMenu.getSlot(11).getItem();
            return item.is(Items.PLAYER_HEAD) && ServerAmounts.normalize(item.getHoverName().getString()).equals("лайт");
        }
    }

    public ReconnectCommand() {
        super("rct", "Перезаход на текущую Лайт анархию через хаб");
    }

    private static boolean isServer(ItemStack stack, Target target) {
        if (!stack.is(Items.PLAYER_HEAD)) {
            return false;
        } else {
            String var2 = ServerAmounts.normalize(stack.getHoverName().getString());
            Matcher matcher = ANARCHY.matcher(var2);
            return matcher.find() ? matcher.group(1)
                .equals(target.type) && 
                Integer.parseInt(matcher.group(2)) == target.number : stack.getCount() == target.number && 
                ServerAmounts.normalize(AuctionLore.combined(stack))
                .replace(" ", "")
                .contains(target.type + "лайт");
        }
    }

    private static boolean clickMenu(Minecraft client, AbstractContainerMenu abstractContainerMenu, int var2) {
        if (ContainerActions.isCurrent(client, abstractContainerMenu) && abstractContainerMenu.isValidSlotIndex(var2)) {
            InventoryClickCoordinator.click(
                client.gameMode, 
                abstractContainerMenu.containerId, 
                var2, 
                0, 
                ContainerInput.PICKUP, 
                client.player);
            return true;
        } else {
            return false;
        }
    }

    private AbstractContainerMenu modeMenu(Minecraft client) {
        if (client.player != null && client.player.containerMenu != client.player.inventoryMenu) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            return !ContainerActions.titleContains(client, "выберите режим") && 
                !isLiteSlot(abstractContainerMenu) ? null : abstractContainerMenu;
        } else {
            return null;
        }
    }

    private void fail(String var1) {
        ChatMessages.addText(ChatMessages.red("RCT: " + var1));
        this.reset();
    }

    private boolean openCompass(Minecraft client, LocalPlayer player) {
        if (player.getMainHandItem().isEmpty()) {
            return false;
        } else {
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            return true;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.step != Step.IDLE) {
            Minecraft client = event.getClient();
            long hubReadySince = System.nanoTime();
            if (hubReadySince > this.deadline) {
                this.fail("Не удалось дождаться " + this.step.description + ".");
            } else {
                String var5 = ServerIdentity.serverHost(client);
                if (!var5.isEmpty() && !var5.contains("holyworld")) {
                    this.reset();
                } else if (client.player != null && client.level != null && client.gameMode != null) {
                    long lastActionTick = client.level.getGameTime();
                    if (lastActionTick != this.lastActionTick) {
                        switch(this.step) {
                            case SELECT_SERVER:
                            default:
                                break;
                            case OPEN_COMPASS:
                                if (this.modeMenu(client) != null) {
                                    this.transition(Step.SELECT_MODE);
                                } else if (sidebarTarget(client) == null && 
                                    client.player.containerMenu == client.player.inventoryMenu && 
                                    client.gui.screen() == null && 
                                    !client.player.getMainHandItem()
                                    .isEmpty()) {
                                    if (this.hubReadySince == 0L) {
                                        this.hubReadySince = hubReadySince;
                                    }
                                    if (hubReadySince - this.hubReadySince >= 500000000L) {
                                        this.transition(Step.OPEN_COMPASS);
                                    }
                                } else {
                                    this.hubReadySince = 0L;
                                }
                                break;
                            case IDLE:
                                if (this.modeMenu(client) != null) {
                                    this.transition(Step.SELECT_MODE);
                                } else if (this.compassAttempts >= 5) {
                                    this.fail("Компас не открыл меню выбора режима.");
                                } else if (hubReadySince >= this.nextCompassAttempt && 
                                    client.gui.screen() == null && 
                                    client.player.containerMenu == client.player.inventoryMenu && 
                                    this.openCompass(client, client.player)) {
                                    this.lastActionTick = lastActionTick;
                                    this.nextCompassAttempt = hubReadySince + 1000000000L;
                                    this.compassAttempts++;
                                    if (this.compassAttempts == 1) {
                                        ChatMessages.addText(ChatMessages.gray("RCT: нажимаю ПКМ компасом в хабе..."));
                                    }
                                    this.transition(Step.SELECT_MODE);
                                }
                                break;
                            case WAIT_JOIN:
                                AbstractContainerMenu abstractContainerMenu = this.modeMenu(client);
                                if (abstractContainerMenu == null) {
                                    if (hubReadySince >= this.nextCompassAttempt && 
                                        client.gui.screen() == null && 
                                        client.player.containerMenu == client.player.inventoryMenu) {
                                        this.transition(Step.OPEN_COMPASS);
                                    }
                                    return;
                                }
                                int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, ReconnectCommand::isLiteMode);
                                if (containerSlot < 0 && isLiteSlot(abstractContainerMenu)) {
                                    containerSlot = 11;
                                }
                                if (containerSlot >= 0 && clickMenu(client, abstractContainerMenu, containerSlot)) {
                                    this.lastActionTick = lastActionTick;
                                    this.transition(Step.SELECT_CATEGORY);
                                }
                                break;
                            case WAIT_HUB:
                                AbstractContainerMenu abstractContainerMenu2 = this.selectorMenu(client);
                                if (abstractContainerMenu2 == null) {
                                    return;
                                }
                                int containerSlot2 = ContainerActions.findContainerSlot(abstractContainerMenu2, stack -> isServer(stack, this.target));
                                if (containerSlot2 >= 0 && clickMenu(client, abstractContainerMenu2, containerSlot2)) {
                                    this.lastActionTick = lastActionTick;
                                    this.transition(Step.WAIT_JOIN);
                                    return;
                                }
                                int containerSlot3 = ContainerActions.findContainerSlot(abstractContainerMenu2, stack2 -> isCategory(stack2, this.target.type));
                                if (containerSlot3 >= 0 && clickMenu(client, abstractContainerMenu2, containerSlot3)) {
                                    this.lastActionTick = lastActionTick;
                                    this.transition(Step.SELECT_SERVER);
                                }
                                break;
                            case SELECT_CATEGORY:
                                AbstractContainerMenu abstractContainerMenu3 = this.selectorMenu(client);
                                if (abstractContainerMenu3 == null) {
                                    return;
                                }
                                int containerSlot4 = ContainerActions.findContainerSlot(abstractContainerMenu3, stack3 -> isServer(stack3, this.target));
                                if (containerSlot4 >= 0 && clickMenu(client, abstractContainerMenu3, containerSlot4)) {
                                    this.lastActionTick = lastActionTick;
                                    this.transition(Step.WAIT_JOIN);
                                }
                                break;
                            case SELECT_MODE:
                                if (this.target.equals(sidebarTarget(client)) && 
                                    client.player.containerMenu == client.player.inventoryMenu) {
                                    ChatMessages.addText(ChatMessages.gray("Подключено к " + this.target.label() + "."));
                                    this.reset();
                                }
                        }
                    }
                }
            }
        }
    }

    private void reset() {
        this.target = null;
        this.step = Step.IDLE;
        this.deadline = 0L;
        this.lastActionTick = -1L;
        this.nextCompassAttempt = 0L;
        this.hubReadySince = 0L;
        this.compassAttempts = 0;
    }

    private static Target sidebarTarget(Minecraft client) {
        if (client.level == null) {
            return null;
        } else {
            Scoreboard scoreboard = client.level.getScoreboard();
            Objective displayObjective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
            if (displayObjective == null) {
                return null;
            } else {
                for (PlayerScoreEntry playerScoreEntry : scoreboard.listPlayerScores(displayObjective)) {
                    if (!playerScoreEntry.isHidden()) {
                        Object var5 = playerScoreEntry.display() == null ? Component.literal(playerScoreEntry.owner()) : playerScoreEntry.display();
                        String string = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(playerScoreEntry.owner()), (Component) var5)
                            .getString();
                        Matcher matcher = ANARCHY.matcher(ServerAmounts.normalize(string));
                        if (matcher.find()) {
                            int number = Integer.parseInt(matcher.group(2));
                            if (number > 0) {
                                return new Target(matcher.group(1), number);
                            }
                        }
                    }
                }
                return null;
            }
        }
    }

    private AbstractContainerMenu selectorMenu(Minecraft client) {
        return client.player != null && 
            client.player.containerMenu != client.player.inventoryMenu && 
            this.modeMenu(client) == null ? client.player.containerMenu : null;
    }

    private int execute() {
        if (mc.player != null && mc.level != null) {
            if (!ServerIdentity.serverHost(mc).contains("holyworld")) {
                ChatMessages.addText(ChatMessages.red("RCT работает только на HolyWorld."));
                return 0;
            } else {
                Target target = sidebarTarget(mc);
                if (target == null) {
                    ChatMessages.addText(ChatMessages.red("Не найдены тип и номер Лайт анархии в скорборде."));
                    return 0;
                } else {
                    this.reset();
                    this.target = target;
                    this.transition(Step.WAIT_HUB);
                    mc.player.connection.sendCommand("hub");
                    ChatMessages.addText(ChatMessages.gray("Перезаход на " + target.label() + "..."));
                    return 1;
                }
            }
        } else {
            return 0;
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.execute());
    }

    static enum Step {

        IDLE(""),
        WAIT_HUB("хаба"),
        OPEN_COMPASS("компаса"),
        SELECT_MODE("выбора режима"),
        SELECT_CATEGORY("выбора категории"),
        SELECT_SERVER("нужного номера"),
        WAIT_JOIN("входа на анархию");

        private final String description;

        private Step(String description) {
            this.description = description;
        }
    }

    record Target(String type, int number) {

        String label() {
            String var1 = this.type.substring(0, 1).toUpperCase(Locale.ROOT) + this.type.substring(1);
            return var1 + "Лайт #" + this.number;
        }
    }
}
