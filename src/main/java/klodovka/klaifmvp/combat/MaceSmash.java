package klodovka.klaifmvp.combat;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class MaceSmash {

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    public static void perform(int var0, boolean var1, IntSupplier intSupplier, IntConsumer intConsumer, Runnable runnable) {
        if (var0 >= 0 && var0 <= 8) {
            int asInt = intSupplier.getAsInt();
            boolean var9 = false;
            try {
                var9 = true;
                if (asInt != var0) {
                    intConsumer.accept(var0);
                }
                runnable.run();
                var9 = false;
            } finally {
                if (var9) {
                    if (!var1) {
                    }
                    if (asInt != var0 && intSupplier.getAsInt() == var0) {
                        intConsumer.accept(asInt);
                    }
                }
            }
            if (var1 && asInt != var0 && intSupplier.getAsInt() == var0) {
                intConsumer.accept(asInt);
            }
        } else {
            throw new IllegalArgumentException("Invalid mace hotbar slot");
        }
    }

    private MaceSmash() {
    }

    public static boolean canSmash(double var0, double var2, double var4, boolean var6, boolean var7) {
        return Double.isFinite(var0) && 
            Double.isFinite(var2) && 
            Double.isFinite(var4) && 
            !var6 && 
            !var7 && 
            var4 < 0.0 && 
            var0 > 1.5 && 
            var0 >= var2;
    }
}
