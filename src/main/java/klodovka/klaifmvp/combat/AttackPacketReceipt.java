package klodovka.klaifmvp.combat;

public final class AttackPacketReceipt {

    private Object player;

    private Object connection;

    private boolean pending;

    private boolean sent;

    public void accepted(Object var1, Object var2) {
        if (this.pending && this.player == var1 && this.connection == var2) {
            this.sent = true;
        }
    }

    public void begin(Object player, Object connection) {
        this.clear();
        if (player != null && connection != null) {
            this.player = player;
            this.connection = connection;
            this.pending = true;
        }
    }

    public boolean finish(Object var1, Object var2, boolean var3) {
        boolean var4 = this.pending && this.sent && var3 && this.player == var1 && this.connection == var2;
        this.clear();
        return var4;
    }

    public void clear() {
        this.player = this.connection = null;
        this.pending = this.sent = false;
    }
}
