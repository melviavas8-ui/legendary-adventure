package klodovka.klaifmvp.chat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.friend.FriendManager.FriendEntry;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.NameProtectModule;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class NameProtection {

    private static final FontDescription VISIBLE_NAMES_FONT = new Resource(Identifier.parse("daamky:visible_names"));

    private static final ThreadLocal<Boolean> FRIEND_NAMES_VISIBLE = new ThreadLocal<>();

    private static final ThreadLocal<ProtectionCache> PROTECTED = ThreadLocal.withInitial(ProtectionCache::new);

    private static final ThreadLocal<RulesCache> RULES = ThreadLocal.withInitial(RulesCache::new);

    private static final Rules EMPTY_RULES = new Rules(List.of(), List.of());

    private static List<String> ownNames() {
        ArrayList<String> list = new ArrayList();
        boolean var1 = Boolean.TRUE.equals(FRIEND_NAMES_VISIBLE.get());
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            if (client.getUser() != null) {
                addOwnName(list, client.getUser().getName(), var1);
            }
            if (client.player != null && client.player.getGameProfile() != null) {
                addOwnName(list, client.player.getGameProfile().name(), var1);
            }
        }
        return list;
    }

    public static String protect(String var0) {
        if (var0 != null && !var0.isEmpty()) {
            Rules rules2 = rules();
            if (!rules2.names().isEmpty() && !cached(var0, rules2)) {
                ProtectionCache protectionCache = PROTECTED.get();
                String var3 = protectionCache.strings.get(var0);
                if (var3 != null) {
                    if (var3.equals(var0)) {
                        return var0;
                    } else {
                        remember(var3, rules2);
                        return var3;
                    }
                } else {
                    StringBuilder textBuilder = new StringBuilder(var0.length());
                    boolean var5 = false;
                    int var6 = 0;
                    while (var6 < var0.length()) {
                        String var7 = null;
                        for (String var9 : rules2.outputs()) {
                            if (var0.startsWith(var9, var6) && boundary(var0, var6, var9.length())) {
                                var7 = var9;
                                break;
                            }
                        }
                        if (var7 != null) {
                            textBuilder.append(var7);
                            var6 += var7.length();
                        } else {
                            Replacement replacement = null;
                            var iterator = rules2.names().iterator();
                            while (true) {
                                if (iterator.hasNext()) {
                                    Replacement replacement2 = (Replacement) iterator.next();
                                    if (!var0.regionMatches(
                                        true, 
                                        var6, 
                                        replacement2.name(), 
                                        0, 
                                        replacement2.name()
                                        .length()) || 
                                        !boundary(var0, var6, replacement2.name()
                                        .length())) {
                                        continue;
                                    }
                                    replacement = replacement2;
                                }
                                if (replacement == null) {
                                    textBuilder.append(var0.charAt(var6++));
                                } else {
                                    textBuilder.append(replacement.value());
                                    var6 += replacement.name().length();
                                    var5 = true;
                                }
                                break;
                            }
                        }
                    }
                    String var11 = var5 ? textBuilder.toString() : var0;
                    protectionCache.strings.put(var0, var11);
                    if (var5) {
                        remember(var11, rules2);
                    }
                    return var11;
                }
            } else {
                return var0;
            }
        } else {
            return var0;
        }
    }

    private static boolean boundary(String var0, int var1, int var2) {
        return (var1 == 0 || !nameChar(var0.charAt(var1 - 1))) && (var1 + var2 == var0.length() || !nameChar(var0.charAt(var1 + var2)));
    }

    public static FormattedCharSequence protect(FormattedCharSequence text) {
        if (text == null) {
            return null;
        } else {
            Rules rules2 = rules();
            if (!rules2.names().isEmpty() && !cached(text, rules2)) {
                ArrayList<Integer> list = new ArrayList();
                ArrayList<Style> styles = new ArrayList();
                text.accept((var2x, style, var4x) -> {
                    list.add(var4x);
                    styles.add(style);
                    return true;
                });
                var parts = replaceStyled(list, styles, rules2);
                if (parts == null) {
                    return text;
                } else {
                    FormattedCharSequence text2 = FormattedCharSequence.composite(parts.stream()
                        .map(part -> FormattedCharSequence.forward(part.text(), part.style()))
                        .toList());
                    remember(text2, rules2);
                    return text2;
                }
            } else {
                return text;
            }
        }
    }

    private static boolean visibleNames(Style style) {
        return VISIBLE_NAMES_FONT.equals(style.getFont());
    }

    public static String fakeName() {
        NameProtectModule feature = ModuleManager.INSTANCE.getFeature(NameProtectModule.class);
        if (feature != null && feature.isEnabled()) {
            String var1 = feature.name.getValue();
            return var1 == null ? "" : var1.trim();
        } else {
            return "";
        }
    }

    public static Component protect(Component text) {
        return text == null ? null : (Component) protectText(text);
    }

    private static List<Part> replaceStyled(List<Integer> list, List<Style> styles, Rules rules) {
        int[] values = list.stream().mapToInt(Integer::intValue).toArray();
        var valuesList = rules.names().stream().map(replacement -> replacement.name().codePoints().toArray()).toList();
        List<int[]> valuesList2 = rules.outputs().stream().map(var0x -> var0x.codePoints().toArray()).toList();
        PartsBuilder partsBuilder = new PartsBuilder();
        boolean var7 = false;
        int index = 0;
        while (index < values.length) {
            int var9 = 0;
            for (int[] values2 : valuesList2) {
                if (matches(values, index, values2, false) && boundary(values, styles, index, values2.length)) {
                    var9 = values2.length;
                    break;
                }
            }
            if (var9 > 0) {
                for (int index2 = index + var9; index < index2; index++) {
                    partsBuilder.append(new String(Character.toChars(values[index])), (Style) styles.get(index));
                }
            } else {
                int var13 = -1;
                int var15 = 0;
                while (true) {
                    if (var15 < valuesList.size()) {
                        int var12 = ((int[]) valuesList.get(var15)).length;
                        if (!matches(values, index, (int[]) valuesList.get(var15), true) || 
                            !boundary(values, styles, index, var12) || 
                            !styles.subList(index, index + var12)
                            .stream()
                            .noneMatch(NameProtection::visibleNames)) {
                            var15++;
                            continue;
                        }
                        var13 = var15;
                    }
                    if (var13 < 0) {
                        partsBuilder.append(new String(Character.toChars(values[index])), (Style) styles.get(index));
                        index++;
                    } else {
                        partsBuilder.append(rules.names().get(var13).value(), (Style) styles.get(index));
                        index += ((int[]) valuesList.get(var13)).length;
                        var7 = true;
                    }
                    break;
                }
            }
        }
        return var7 ? partsBuilder.finish() : null;
    }

    private static boolean boundary(int[] values, List<Style> styles, int var2, int var3) {
        int index = var2 + var3;
        boolean var5 = var2 == 0 || !nameChar(values[var2 - 1]) || !((Style) styles.get(var2 - 1)).equals(styles.get(var2));
        boolean var6 = index == values.length || !nameChar(values[index]) || !((Style) styles.get(index)).equals(styles.get(index - 1));
        return var5 && var6;
    }

    public static List<String> realNames() {
        return rules().names().stream().map(Replacement::name).toList();
    }

    private static void remember(Object var0, Rules rules) {
        cached(var0, rules);
        ProtectionCache protectionCache = PROTECTED.get();
        if (protectionCache.outputs.size() >= 1024) {
            protectionCache.outputs.clear();
        }
        protectionCache.outputs.put(var0, Boolean.TRUE);
    }

    public static String realName() {
        var list = ownNames();
        return list.isEmpty() ? "" : (String) list.getFirst();
    }

    public static MutableComponent visibleFriendNames(Component text) {
        return text.copy().withStyle(text.getStyle().withFont(VISIBLE_NAMES_FONT));
    }

    private static Rules rules() {
        NameProtectModule feature = ModuleManager.INSTANCE.getFeature(NameProtectModule.class);
        if (feature != null && feature.isEnabled()) {
            Minecraft client = Minecraft.getInstance();
            String user = client != null && client.getUser() != null ? client.getUser().getName() : null;
            String player = client != null && 
                client.player != null && 
                client.player.getGameProfile() != null ? client.player.getGameProfile()
                .name() : null;
            boolean visible = Boolean.TRUE.equals(FRIEND_NAMES_VISIBLE.get());
            String fake = feature.name.getValue();
            boolean apply = feature.applyToFriends.getValue();
            long revision = FriendManager.INSTANCE.revision();
            RulesCache rulesCache = RULES.get();
            if (rulesCache.rules != null && 
                rulesCache.feature == feature && 
                rulesCache.revision == revision && 
                rulesCache.visible == visible && 
                rulesCache.apply == apply && 
                Objects.equals(rulesCache.user, user) && 
                Objects.equals(rulesCache.player, player) && 
                Objects.equals(rulesCache.fake, fake)) {
                return rulesCache.rules;
            } else {
                String var10 = fakeName();
                LinkedHashMap<String, String> map = new LinkedHashMap();
                List<String> list = ownNames();
                if (!var10.isEmpty()) {
                    for (String var14 : list) {
                        map.put(var14, var10);
                    }
                }
                if (!Boolean.TRUE.equals(FRIEND_NAMES_VISIBLE.get())) {
                    for (FriendEntry friendEntry : FriendManager.INSTANCE.getEntries()) {
                        if (!list.stream().anyMatch(var1x -> var1x.equalsIgnoreCase(friendEntry.name()))) {
                            String var15 = !friendEntry.alias()
                                .isEmpty() ? friendEntry.alias() : (feature.applyToFriends.getValue() ? var10 : "");
                            if (!var15.isEmpty()) {
                                map.put(friendEntry.name(), var15);
                            }
                        }
                    }
                }
                var replacements = map.entrySet()
                    .stream()
                    .map(entry -> new Replacement((String) entry.getKey(), (String) entry.getValue()))
                    .sorted(Comparator.<Replacement>comparingInt(replacement -> replacement.name()
                    .length())
                    .reversed())
                    .toList();
                var list2 = map.values()
                    .stream()
                    .distinct()
                    .filter(var1x -> map.keySet()
                    .stream()
                    .noneMatch(var1xx -> var1xx.equalsIgnoreCase(var1x)))
                    .sorted(Comparator.comparingInt(String::length)
                    .reversed())
                    .toList();
                rulesCache.feature = feature;
                rulesCache.revision = revision;
                rulesCache.visible = visible;
                rulesCache.apply = apply;
                rulesCache.user = user;
                rulesCache.player = player;
                rulesCache.fake = fake;
                return rulesCache.rules = new Rules(replacements, list2);
            }
        } else {
            return EMPTY_RULES;
        }
    }

    private static FormattedText protectText(FormattedText text) {
        Rules rules2 = rules();
        if (!rules2.names().isEmpty() && !cached(text, rules2)) {
            ArrayList<Integer> list = new ArrayList();
            ArrayList<Style> styles = new ArrayList();
            text.visit((style, var3x) -> {
                var3x.codePoints().forEach(var3xx -> {
                    list.add(var3xx);
                    styles.add(style);
                });
                return Optional.empty();
            }, Style.EMPTY);
            List<Part> parts = replaceStyled(list, styles, rules2);
            if (parts == null) {
                return text;
            } else {
                MutableComponent text2 = Component.empty();
                for (Part part : parts) {
                    text2.append(Component.literal(part.text()).withStyle(part.style()));
                }
                remember(text2, rules2);
                remember(text2.getVisualOrderText(), rules2);
                return text2;
            }
        } else {
            return text;
        }
    }

    private static boolean nameChar(int var0) {
        return var0 >= 97 && var0 <= 122 || var0 >= 65 && var0 <= 90 || var0 >= 48 && var0 <= 57 || var0 == 95;
    }

    private NameProtection() {
    }

    private static boolean boundary(int[] values, int var1, int var2) {
        return (var1 == 0 || !nameChar(values[var1 - 1])) && (var1 + var2 == values.length || !nameChar(values[var1 + var2]));
    }

    public static FormattedText protect(FormattedText text) {
        return text == null ? null : protectText(text);
    }

    private static boolean matches(int[] values, int var1, int[] values2, boolean var3) {
        if (var1 + values2.length > values.length) {
            return false;
        } else {
            for (int index = 0; index < values2.length; index++) {
                if (var3 ? Character.toLowerCase(values[var1 + index]) != Character.toLowerCase(values2[index]) : values[var1 + index] != values2[index]) {
                    return false;
                }
            }
            return true;
        }
    }

    public static Object cacheKey() {
        return rules();
    }

    private static boolean cached(Object var0, Rules rules) {
        ProtectionCache protectionCache = PROTECTED.get();
        if (!rules.equals(protectionCache.rules)) {
            protectionCache.outputs.clear();
            protectionCache.strings.clear();
            protectionCache.rules = rules;
        }
        return protectionCache.outputs.containsKey(var0);
    }

    private static void addOwnName(List<String> list, String var1, boolean var2) {
        if (var1 != null && !var1.isBlank() && !list.stream().anyMatch(var1x -> var1x.equalsIgnoreCase(var1))) {
            if (!var2 || !FriendManager.INSTANCE.isFriend(var1)) {
                list.add(var1.trim());
            }
        }
    }

    public static void withFriendNamesVisible(Runnable runnable) {
        Boolean var1 = FRIEND_NAMES_VISIBLE.get();
        FRIEND_NAMES_VISIBLE.set(true);
        try {
            runnable.run();
        } finally {
            if (var1 == null) {
                FRIEND_NAMES_VISIBLE.remove();
            } else {
                FRIEND_NAMES_VISIBLE.set(var1);
            }
        }
    }

    record Part(String text, Style style) {
    }

    static final class PartsBuilder {

        private Style style;

        private final List<Part> parts = new ArrayList<>();

        private final StringBuilder buffer = new StringBuilder();

        private PartsBuilder() {
        }

        List<Part> finish() {
            this.flush();
            return this.parts;
        }

        void append(String var1, Style style) {
            if (this.style != null && !this.style.equals(style)) {
                this.flush();
            }
            this.style = style;
            this.buffer.append(var1);
        }

        private void flush() {
            if (!this.buffer.isEmpty()) {
                this.parts.add(new Part(this.buffer.toString(), this.style));
            }
            this.buffer.setLength(0);
        }
    }

    static final class ProtectionCache {

        private final Map<String, String> strings;

        private final IdentityHashMap<Object, Boolean> outputs = new IdentityHashMap<>();

        private Rules rules;

        private ProtectionCache() {
            this.strings = new LinkedHashMap<String, String>(128, 0.75F, true) {

                {
                    Objects.requireNonNull(ProtectionCache.this);
                }

                @Override
                protected boolean removeEldestEntry(Entry<String, String> entry) {
                    return this.size() > 1024;
                }
            };
        }
    }

    record Replacement(String name, String value) {
    }

    record Rules(List<Replacement> names, List<String> outputs) {
    }

    static final class RulesCache {

        private String user;

        private boolean visible;

        private String player;

        private Rules rules;

        private boolean apply;

        private String fake;

        private NameProtectModule feature;

        private long revision;

        private RulesCache() {
        }
    }
}
