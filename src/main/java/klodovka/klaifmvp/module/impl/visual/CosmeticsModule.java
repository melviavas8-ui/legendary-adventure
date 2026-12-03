package klodovka.klaifmvp.module.impl.visual;

import java.util.LinkedHashMap;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.CosmeticLabels;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class CosmeticsModule extends Module {

    private final Map<String, Map<String, String>> choices;

    private final Map<String, ModeSetting> selections;

    public final NumberSetting hatSize;

    public final ButtonSetting openMenu;

    public final NumberSetting wingSize;

    public final ModeSetting section = this.register(new ModeSetting("Раздел", "Крылья", CosmeticLabels.SECTIONS.values()
        .toArray(String[]::new)).nonPersistent());

    public final BooleanSetting showOnFriends;

    public void select(String var1, String var2) {
        var map = this.choices.get(var1);
        if (map != null) {
            map.forEach((var3x, var4) -> {
                if (var4.equals(var2)) {
                    this.selections.get(var1).setValue(var3x);
                }
            });
        }
    }

    public String selection(String var1) {
        ModeSetting modeSetting = this.selections.get(var1);
        return modeSetting == null ? "" : this.choices.get(var1).getOrDefault(modeSetting.getValue(), "");
    }

    public static CosmeticsModule getInstance() {
        return ModuleManager.INSTANCE.getFeature(CosmeticsModule.class);
    }

    public CosmeticsModule() {
        super("Cosmetics", "Крылья, шляпы, маски, питомцы, уши и плащи", ModuleCategory.VISUAL, -1);
        this.openMenu = this.register(new ButtonSetting(
            "Открыть косметику",
            "Открыть",
            () -> ClickGuiManager.openCosmetics(Minecraft.getInstance())
        ).fullWidth());
        this.selections = new LinkedHashMap<>();
        this.choices = new LinkedHashMap<>();
        this.showOnFriends = this.register(new BooleanSetting("На друзей", true).configKey("cosmetics.showOnFriends"));
        CosmeticLabels.SECTIONS.forEach((var1, name) -> {
            var map = CosmeticLabels.choices(var1);
            this.choices.put(var1, map);
            this.selections.put(var1, this.register(new ModeSetting(name, "Ничего", map.keySet()
                .toArray(String[]::new)).configKey("cosmetics.dropdown." + var1)
                .visibleWhen(() -> this.section.is(name))));
        });
        this.wingSize = this.register(new NumberSetting(
            "Размер крыльев", 
            1.0, 
            0.6, 
            1.5, 
            0.05, 
            "x").configKey("cosmetics.dropdown.wings.size")
            .visibleWhen(() -> this.section.is("Крылья") && 
            !this.selection("wings")
            .isEmpty()));
        this.hatSize = this.register(new NumberSetting(
            "Размер шляпы", 
            1.0, 
            0.85, 
            1.25, 
            0.05, 
            "x").configKey("cosmetics.dropdown.hats.size")
            .visibleWhen(() -> this.section.is("Шляпы") && 
            !this.selection("hats")
            .isEmpty()));
    }
}
