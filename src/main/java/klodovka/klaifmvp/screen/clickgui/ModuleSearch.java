package klodovka.klaifmvp.screen.clickgui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.Module;

final class ModuleSearch {

    private final Predicate<Module> visible;

    private final List<Module> registry = new ArrayList<>();

    private final Map<Integer, List<Module>> groups = new HashMap<>();

    private String query;

    private final ToIntFunction<Module> group;

    private Language language;

    List<Module> group(int var1) {
        return this.groups.getOrDefault(var1, List.of());
    }

    void refresh(Collection<Module> modules, String query, Language language) {
        boolean var4 = modules.size() != this.registry.size();
        if (!var4) {
            int var5 = 0;
            for (Module module : modules) {
                if (module != this.registry.get(var5++)) {
                    var4 = true;
                    break;
                }
            }
        }
        if (var4 || !query.equals(this.query) || language != this.language) {
            this.registry.clear();
            this.registry.addAll(modules);
            this.query = query;
            this.language = language;
            this.groups.clear();
            for (Module module2 : this.registry) {
                if (this.visible.test(module2) && 
                    (this.query.isEmpty() || 
                    (module2.getName() + " " + Translations.featureDescription(module2.getDescription())).toLowerCase(Locale.ROOT)
                    .contains(this.query))) {
                    this.groups.computeIfAbsent(this.group.applyAsInt(module2), var0 -> new ArrayList<>()).add(module2);
                }
            }
            this.groups.replaceAll((var0, modules2) -> {
                modules2.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
                return List.copyOf(modules2);
            });
        }
    }

    ModuleSearch(ToIntFunction<Module> group, Predicate<Module> visible) {
        this.group = group;
        this.visible = visible;
    }
}
