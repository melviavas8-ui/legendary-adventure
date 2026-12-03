package klodovka.klaifmvp.inventory;

final class InventoryClickBatch {

    private int container;

    private boolean pending;

    private Object session;

    void changed(Object session, int container) {
        this.session = session;
        this.container = container;
        this.pending = true;
    }

    void closed(Object var1, int var2) {
        if (this.session == var1 && this.container == var2) {
            this.reset();
        }
    }

    boolean take(Object var1, int var2, boolean var3, boolean var4, boolean var5, boolean var6) {
        if (!this.pending) {
            return false;
        } else if (this.session != var1 || this.container != var2 || !var3) {
            this.reset();
            return false;
        } else if (var4 && !var5 && !var6) {
            this.reset();
            return true;
        } else {
            return false;
        }
    }

    void reset() {
        this.pending = false;
        this.session = null;
    }
}
