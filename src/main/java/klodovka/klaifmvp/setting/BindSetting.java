package klodovka.klaifmvp.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.module.BindMode;

public final class BindSetting extends Setting<List<Integer>> {

    private List<Meta> meta = List.of();

    public static final int UNBOUND = -1;

    private static final int MOUSE_FLAG = 1073741824;

    public boolean hasIndex(int var1) {
        return var1 >= 0 && var1 < this.getValue().size();
    }

    public static int migrateLegacyGlfwCode(int var0) {
        if (var0 == -1) {
            return -1;
        } else if (isMouse(var0)) {
            int var1 = rawButton(var0);
            int var2 = var1 == 1 ? 3 : (var1 == 2 ? 2 : var1 + 1);
            return mouse(var2);
        } else if (var0 >= 65 && var0 <= 90) {
            return 4 + var0 - 65;
        } else if (var0 >= 290 && var0 <= 301) {
            return 58 + var0 - 290;
        } else if (var0 >= 302 && var0 <= 313) {
            return 104 + var0 - 302;
        } else if (var0 >= 321 && var0 <= 329) {
            return 89 + var0 - 321;
        } else {
            return switch(var0) {
                case 32 ->
                    44;
                case 39 ->
                    52;
                case 44 ->
                    54;
                case 45 ->
                    45;
                case 46 ->
                    55;
                case 47 ->
                    56;
                case 48 ->
                    39;
                case 49 ->
                    30;
                case 50 ->
                    31;
                case 51 ->
                    32;
                case 52 ->
                    33;
                case 53 ->
                    34;
                case 54 ->
                    35;
                case 55 ->
                    36;
                case 56 ->
                    37;
                case 57 ->
                    38;
                case 59 ->
                    51;
                case 61 ->
                    46;
                case 91 ->
                    47;
                case 92 ->
                    49;
                case 93 ->
                    48;
                case 96 ->
                    53;
                case 256 ->
                    41;
                case 257 ->
                    40;
                case 258 ->
                    43;
                case 259 ->
                    42;
                case 260 ->
                    73;
                case 261 ->
                    76;
                case 262 ->
                    79;
                case 263 ->
                    80;
                case 264 ->
                    81;
                case 265 ->
                    82;
                case 266 ->
                    75;
                case 267 ->
                    78;
                case 268 ->
                    74;
                case 269 ->
                    77;
                case 280 ->
                    57;
                case 281 ->
                    71;
                case 282 ->
                    83;
                case 283 ->
                    70;
                case 284 ->
                    72;
                case 320 ->
                    98;
                case 330 ->
                    99;
                case 331 ->
                    84;
                case 332 ->
                    85;
                case 333 ->
                    86;
                case 334 ->
                    87;
                case 335 ->
                    88;
                case 336 ->
                    103;
                case 340 ->
                    225;
                case 341 ->
                    224;
                case 342 ->
                    226;
                case 343 ->
                    227;
                case 344 ->
                    229;
                case 345 ->
                    228;
                case 346 ->
                    230;
                case 347 ->
                    231;
                case 348 ->
                    101;
                default ->
                    -1;
            };
        }
    }

    public JsonElement writeVisibility() {
        JsonArray array = new JsonArray();
        for (Meta meta : this.alignedMeta()) {
            array.add(meta.visible());
        }
        return array;
    }

    public void setSingle(int var1) {
        Meta meta = this.getMeta(0);
        this.setValue(var1 == -1 ? List.of() : List.of(var1));
        this.meta = this.getValue().isEmpty() ? List.of() : List.of(meta);
    }

    public int setAt(int var1, int var2) {
        if (var1 < 0) {
            return this.add(var2);
        } else {
            int var3 = this.normalizeCode(var2);
            ArrayList<Integer> list = new ArrayList<>(this.getValue());
            if (var3 == -1) {
                this.removeAt(var1);
                return -1;
            } else {
                ArrayList<Meta> metas = new ArrayList<>(this.alignedMeta());
                if (var1 >= list.size()) {
                    list.add(var3);
                    metas.add(Meta.DEFAULT);
                } else {
                    list.set(var1, var3);
                }
                LinkedHashSet<Integer> set = new LinkedHashSet();
                ArrayList<Integer> list2 = new ArrayList();
                ArrayList<Meta> metas2 = new ArrayList();
                int var9 = -1;
                for (int index = 0; index < list.size(); index++) {
                    int var11 = (Integer) list.get(index);
                    Meta meta = index < metas.size() ? (Meta) metas.get(index) : Meta.DEFAULT;
                    boolean var13 = set.add(var11);
                    if (var13) {
                        list2.add(var11);
                        metas2.add(meta);
                        if (index == var1) {
                            var9 = list2.size() - 1;
                        }
                    }
                    if (!var13 && var11 == var3 && index == var1) {
                        var9 = list2.indexOf(var3);
                        if (var9 >= 0) {
                            metas2.set(var9, meta);
                        }
                    }
                }
                this.setValue(list2);
                this.meta = this.fitMeta(metas2, this.getValue().size());
                return var9 >= 0 ? var9 : this.getValue().indexOf(var3);
            }
        }
    }

    public BindMode getMode(int var1, BindMode bindMode) {
        if (!this.hasIndex(var1)) {
            return bindMode == null ? BindMode.TOGGLE : bindMode;
        } else {
            return this.getMeta(var1).mode();
        }
    }

    protected List<Integer> normalize(List<Integer> list) {
        if (list != null && !list.isEmpty()) {
            LinkedHashSet<Integer> set = new LinkedHashSet();
            for (Integer var4 : list) {
                int var5 = this.normalizeCode(var4);
                if (var5 != -1) {
                    set.add(var5);
                }
            }
            return set.isEmpty() ? List.of() : List.copyOf(set);
        } else {
            return List.of();
        }
    }

    public boolean isVisibleAt(int var1) {
        return !this.hasIndex(var1) || this.getMeta(var1).visible();
    }

    public static int key(int var0) {
        return var0;
    }

    public void readVisibility(JsonElement element) {
        if (element != null && element.isJsonArray()) {
            ArrayList list = new ArrayList<>(this.alignedMeta());
            JsonArray asJsonArray = element.getAsJsonArray();
            for (int index = 0; index < list.size() && index < asJsonArray.size(); index++) {
                JsonElement element2 = asJsonArray.get(index);
                if (element2 != null && element2.isJsonPrimitive()) {
                    list.set(index, ((Meta) list.get(index)).withVisible(element2.getAsBoolean()));
                }
            }
            this.meta = List.copyOf(list);
        }
    }

    public static boolean isKeyboard(int var0) {
        return var0 != -1 && !isMouse(var0);
    }

    private Meta getMeta(int var1) {
        return var1 >= 0 && var1 < this.meta.size() ? this.meta.get(var1) : Meta.DEFAULT;
    }

    private static String englishKeyName(String var0) {
        String[] values = var0.split("[._]");
        StringBuilder textBuilder = new StringBuilder(var0.length());
        for (String var6 : values) {
            if (!var6.isEmpty()) {
                if (!textBuilder.isEmpty()) {
                    textBuilder.append(' ');
                }
                if (var6.matches("f\\d{1,2}")) {
                    textBuilder.append(var6.toUpperCase(Locale.ROOT));
                } else if (var6.equals("kp")) {
                    textBuilder.append("Numpad");
                } else {
                    textBuilder.append(var6.substring(0, 1).toUpperCase(Locale.ROOT));
                    textBuilder.append(var6.substring(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        return textBuilder.toString();
    }

    private void updateMeta(int var1, Meta meta) {
        ArrayList list = new ArrayList<>(this.alignedMeta());
        list.set(var1, meta);
        this.meta = List.copyOf(list);
    }

    public boolean matchesCode(int var1) {
        return var1 != -1 && this.getValue().contains(var1);
    }

    public static int mouse(int var0) {
        return 1073741824 | var0;
    }

    public boolean matchesMouse(int var1) {
        return this.matchesCode(mouse(var1));
    }

    protected List<Integer> readValue(JsonElement element) {
        if (element != null && !element.isJsonNull()) {
            if (element.isJsonArray()) {
                ArrayList<Integer> list = new ArrayList();
                for (JsonElement element2 : element.getAsJsonArray()) {
                    if (element2 != null && element2.isJsonPrimitive()) {
                        list.add(element2.getAsInt());
                    }
                }
                return list;
            } else {
                if (element.isJsonPrimitive()) {
                    JsonPrimitive asJsonPrimitive = element.getAsJsonPrimitive();
                    if (asJsonPrimitive.isNumber()) {
                        int asInt = asJsonPrimitive.getAsInt();
                        return asInt == -1 ? List.of() : List.of(asInt);
                    }
                }
                return List.of();
            }
        } else {
            return List.of();
        }
    }

    private int normalizeCode(Integer var1) {
        if (var1 == null) {
            return -1;
        } else {
            return var1 < -1 ? -1 : var1;
        }
    }

    private List<Meta> alignedMeta() {
        return this.fitMeta(this.meta, this.getValue().size());
    }

    public int get(int var1) {
        return this.getValue().get(var1);
    }

    public int add(int var1) {
        int var2 = this.normalizeCode(var1);
        if (var2 == -1) {
            return -1;
        } else {
            ArrayList<Integer> list = new ArrayList<>(this.getValue());
            int var4 = list.indexOf(var2);
            if (var4 >= 0) {
                return var4;
            } else {
                ArrayList<Meta> metas = new ArrayList<>(this.alignedMeta());
                list.add(var2);
                this.setValue(list);
                metas.add(Meta.DEFAULT);
                this.meta = this.fitMeta(metas, this.getValue().size());
                return list.size() - 1;
            }
        }
    }

    public void setAllModes(BindMode bindMode) {
        if (bindMode != null && !this.getValue().isEmpty()) {
            ArrayList<Meta> metas = new ArrayList();
            for (Meta meta : this.alignedMeta()) {
                metas.add(meta.withMode(bindMode));
            }
            this.meta = List.copyOf(metas);
        } else {
            this.meta = List.of();
        }
    }

    public BindMode getModeForCode(int var1, BindMode bindMode) {
        int var3 = this.getValue().indexOf(var1);
        return this.getMode(var3, bindMode);
    }

    public static boolean isMouse(int var0) {
        return var0 != -1 && (var0 & 1073741824) != 0;
    }

    public static String describe(int var0) {
        if (var0 == -1) {
            return "None";
        } else {
            String var1 = isMouse(var0) ? Type.MOUSE.getOrCreate(rawButton(var0)).getName() : Type.KEYBOARD.getOrCreate(var0).getName();
            if (var1.startsWith("key.keyboard.")) {
                return englishKeyName(var1.substring("key.keyboard.".length()));
            } else {
                return var1.startsWith("key.mouse.") ? "Mouse " + englishKeyName(var1.substring("key.mouse.".length())) : englishKeyName(var1);
            }
        }
    }

    public BindSetting(String name, List<Integer> list) {
        super(name, list == null ? List.of() : List.copyOf(list));
    }

    public String getDisplayValue() {
        return this.isBound() ? this.getDisplayValue(0) : "None";
    }

    public boolean contains(int var1) {
        return this.getValue().contains(var1);
    }

    public BindSetting(String name, int var2) {
        this(name, var2 == -1 ? List.of() : List.of(var2));
    }

    // $VF: Removed empty exception range
    private BindMode readMode(JsonElement element) {
        if (element != null && element.isJsonPrimitive()) {
            try {
                return BindMode.valueOf(element.getAsString());
            } catch (IllegalArgumentException failure) {
                return null;
            }
        } else {
            return null;
        }
    }

    public boolean matches(int var1) {
        return this.matchesCode(key(var1));
    }

    public boolean isEmpty() {
        return this.getValue().isEmpty();
    }

    public int size() {
        return this.getValue().size();
    }

    public boolean isBound() {
        return !this.getValue().isEmpty();
    }

    private List<Meta> fitMeta(List<Meta> metas, int var2) {
        if (var2 <= 0) {
            return List.of();
        } else {
            ArrayList list = new ArrayList(var2);
            for (int index = 0; index < var2; index++) {
                Meta meta = metas != null && index < metas.size() ? (Meta) metas.get(index) : null;
                list.add(meta == null ? Meta.DEFAULT : meta);
            }
            return List.copyOf(list);
        }
    }

    public void setVisibleAt(int var1, boolean visible) {
        if (this.hasIndex(var1)) {
            this.updateMeta(var1, this.getMeta(var1).withVisible(visible));
        }
    }

    public JsonElement writeModes() {
        JsonArray array = new JsonArray();
        for (Meta meta : this.alignedMeta()) {
            array.add(meta.mode().name());
        }
        return array;
    }

    public void setMode(int var1, BindMode bindMode) {
        if (this.hasIndex(var1) && bindMode != null) {
            this.updateMeta(var1, this.getMeta(var1).withMode(bindMode));
        }
    }

    public String getDisplayValue(int var1) {
        return !this.hasIndex(var1) ? "None" : describe(this.get(var1));
    }

    protected JsonElement writeValue(List<Integer> list) {
        JsonArray array = new JsonArray();
        for (Integer var4 : this.normalize(list)) {
            array.add(var4);
        }
        return array;
    }

    public void clear() {
        this.setValue(List.of());
        this.meta = List.of();
    }

    public static int rawButton(int var0) {
        return var0 & -1073741825;
    }

    public void readModes(JsonElement element) {
        ArrayList<BindMode> bindModes = new ArrayList();
        if (element != null && element.isJsonArray()) {
            for (JsonElement element2 : element.getAsJsonArray()) {
                BindMode mode = this.readMode(element2);
                if (mode != null) {
                    bindModes.add(mode);
                }
            }
        } else if (element != null && !element.isJsonNull()) {
            BindMode mode2 = this.readMode(element);
            if (mode2 != null) {
                bindModes.add(mode2);
            }
        }
        ArrayList list = new ArrayList<>(this.alignedMeta());
        for (int index = 0; index < list.size() && index < bindModes.size(); index++) {
            list.set(index, ((Meta) list.get(index)).withMode((BindMode) bindModes.get(index)));
        }
        this.meta = List.copyOf(list);
    }

    public void removeAt(int var1) {
        if (this.hasIndex(var1)) {
            ArrayList list = new ArrayList<>(this.getValue());
            ArrayList list2 = new ArrayList<>(this.alignedMeta());
            list.remove(var1);
            if (var1 < list2.size()) {
                list2.remove(var1);
            }
            this.setValue(list);
            this.meta = this.fitMeta(list2, this.getValue().size());
        }
    }

    public BindSetting(String name) {
        this(name, List.of());
    }

    record Meta(BindMode mode, boolean visible) {

        static final Meta DEFAULT = new Meta(BindMode.TOGGLE, true);

        Meta withVisible(boolean visible) {
            return new Meta(this.mode, visible);
        }

        Meta withMode(BindMode bindMode) {
            return new Meta(bindMode, this.visible);
        }
    }
}
