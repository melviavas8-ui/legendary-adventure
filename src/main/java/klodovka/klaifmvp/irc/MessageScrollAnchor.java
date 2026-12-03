package klodovka.klaifmvp.irc;

import java.util.List;
import java.util.function.ToDoubleFunction;

public final class MessageScrollAnchor {

    private MessageScrollAnchor() {
    }

    public static <T> float adjust(List<T> list, List<T> list2, ToDoubleFunction<T> toDoubleFunction, float var3, float var4, float var5) {
        if (!(var3 <= 0.0F) && !list.isEmpty() && !list2.isEmpty()) {
            int var6 = Math.min(list.size(), list2.size());
            while (var6 > 0 && !list.subList(list.size() - var6, list.size()).equals(list2.subList(0, var6))) {
                var6--;
            }
            if (var6 == 0) {
                return Math.clamp(var3, 0.0F, var5);
            } else {
                double var7 = 0.0;
                for (int index = 0; index < list.size() - var6; index++) {
                    var7 += toDoubleFunction.applyAsDouble(list.get(index));
                }
                return Math.clamp(var3 + var5 - var4 + (float) var7, 0.0F, var5);
            }
        } else {
            return 0.0F;
        }
    }
}
