package klodovka.klaifmvp.screen.clickgui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

final class CardLayout {

    static List<Cell> layout(List<String> list, float var1, ToDoubleFunction<String> toDoubleFunction) {
        ArrayList<Cell> cells = new ArrayList();
        float[] values = new float[list.size()];
        for (int index = 0; index < values.length; index++) {
            values[index] = Math.min(var1, (float) toDoubleFunction.applyAsDouble((String) list.get(index)) + 16.0F);
        }
        int var13 = 0;
        for (int index2 = 0; var13 < list.size(); index2++) {
            int index3 = var13;
            float var8;
            for (var8 = 0.0F; index3 < list.size(); index3++) {
                float var9 = values[index3];
                if (index3 > var13 && var8 + var9 > var1) {
                    break;
                }
                var8 += var9;
            }
            float var14 = (var1 - var8) / (index3 - var13);
            float x = 0.0F;
            for (int index4 = var13; index4 < index3; index4++) {
                float width = index4 == index3 - 1 ? var1 - x : values[index4] + var14;
                cells.add(new Cell((String) list.get(index4), x, index2, width));
                x += width;
            }
            var13 = index3;
        }
        return List.copyOf(cells);
    }

    record Cell(String label, float x, int row, float width) {
    }
}
