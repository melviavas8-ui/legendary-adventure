package klodovka.klaifmvp.screen.clickgui;

import klodovka.klaifmvp.module.ModuleCategory;

enum ClickGuiCategory {

    COMBAT(ModuleCategory.COMBAT, "Combat", "4"),
    MOVEMENT(ModuleCategory.MOVEMENT, "Movement", "h"),
    VISUAL(ModuleCategory.VISUAL, "Visuals", "A"),
    PLAYER(ModuleCategory.PLAYER, "Player", "i"),
    MISC(ModuleCategory.MISC, "Misc", "e"),
    PVE(ModuleCategory.PVE, "PVE", "T");

    final ModuleCategory category;

    final String title;

    final String icon;

    // $VF: synthetic field
    private ClickGuiCategory(ModuleCategory category, String title, String icon) {
        this.category = category;
        this.title = title;
        this.icon = icon;
    }
}
