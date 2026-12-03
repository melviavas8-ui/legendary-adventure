package klodovka.klaifmvp.automation.loot;

final class ChestOpenGate {

    static boolean mayOpen(boolean var0, long var1, long var3, int var5, int var6) {
        return var5 <= 0 && (!var0 || var1 >= var3);
    }

    private ChestOpenGate() {
    }
}
