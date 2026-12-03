package klodovka.klaifmvp.screen.clickgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.util.Colors;

public final class ColorHistory {

    private final List<Integer> colors = new ArrayList<>();

    public static final int LIMIT = 16;

    public JsonArray save() {
        JsonArray array = new JsonArray();
        for (int var3 : this.colors) {
            array.add(Colors.toHex(var3));
        }
        return array;
    }

    public List<Integer> colors() {
        return List.copyOf(this.colors);
    }

    public boolean remember(int var1) {
        if (!this.colors.isEmpty() && this.colors.getFirst() == var1) {
            return false;
        } else {
            this.colors.remove(Integer.valueOf(var1));
            this.colors.addFirst(var1);
            if (this.colors.size() > 16) {
                this.colors.removeLast();
            }
            return true;
        }
    }

    public ColorHistory(JsonArray array) {
        if (array != null) {
            for (JsonElement element : array) {
                if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                    Integer var4 = HsvColor.parse(element.getAsString());
                    if (var4 != null && !this.colors.contains(var4)) {
                        this.colors.add(var4);
                    }
                    if (this.colors.size() == 16) {
                        break;
                    }
                }
            }
        }
    }
}
