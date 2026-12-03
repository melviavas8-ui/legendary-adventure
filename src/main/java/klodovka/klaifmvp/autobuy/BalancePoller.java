package klodovka.klaifmvp.autobuy;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class BalancePoller {

    private int awaitTimeout;

    private static final Minecraft mc = Minecraft.getInstance();

    private boolean started;

    private boolean awaitingBalance;

    private int cooldown = 0;

    public void onBalance(long var1) {
        if (this.awaitingBalance) {
            this.awaitingBalance = false;
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            this.cooldown = this.interval(autoBuyConfig);
            if (autoBuyConfig.autoPayNick != null && !autoBuyConfig.autoPayNick.isBlank() && var1 > autoBuyConfig.autoPayKeepBalance) {
                long var4 = var1 - autoBuyConfig.autoPayKeepBalance;
                mc.player.connection.sendCommand("pay " + autoBuyConfig.autoPayNick.trim() + " " + var4);
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§a[AutoPay] Переведено §f" + var4 + "§a игроку §f" + autoBuyConfig.autoPayNick.trim()));
                }
            }
        }
    }

    private int interval(AutoBuyConfig autoBuyConfig) {
        return Math.max(60, autoBuyConfig.autoPayIntervalSeconds * 20);
    }

    public void tick() {
        if (mc.player != null) {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            if (!autoBuyConfig.autoPay) {
                this.started = false;
                this.awaitingBalance = false;
            } else {
                if (!this.started) {
                    this.started = true;
                    this.cooldown = this.interval(autoBuyConfig);
                }
                if (this.awaitingBalance) {
                    this.awaitTimeout--;
                    if (this.awaitTimeout <= 0) {
                        this.awaitingBalance = false;
                        this.cooldown = this.interval(autoBuyConfig);
                    }
                } else if (this.cooldown > 0) {
                    this.cooldown--;
                } else {
                    mc.player.connection.sendCommand("money");
                    this.awaitingBalance = true;
                    this.awaitTimeout = 100;
                }
            }
        }
    }

    public BalancePoller() {
        this.awaitingBalance = false;
        this.awaitTimeout = 0;
        this.started = false;
    }
}
