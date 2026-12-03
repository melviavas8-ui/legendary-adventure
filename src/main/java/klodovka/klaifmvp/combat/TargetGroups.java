package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.combat.TargetSelectionOptions.TargetFilterBuilder;
import klodovka.klaifmvp.setting.MultiSelectSetting;

public final class TargetGroups {

    public static final String NAKED_PLAYERS = "Naked Players";

    public static final String FRIENDS = "Friends";

    public static final String VILLAGERS = "Villagers";

    public static final String MONSTERS = "Monsters";

    public static final String PLAYERS = "Players";

    public static final String INVISIBLES = "Invisibles";

    public static final String ANIMALS = "Animals";

    private TargetGroups() {
    }

    public static TargetFilterBuilder groups(TargetFilterBuilder targetFilterBuilder, MultiSelectSetting multiSelectSetting) {
        return targetFilterBuilder.targetsPlayers(multiSelectSetting.isSelected("Players"))
            .targetsFriends(multiSelectSetting.isSelected("Friends"))
            .targetsNakedPlayers(multiSelectSetting.isSelected("Naked Players"))
            .targetsInvisibles(multiSelectSetting.isSelected("Invisibles"))
            .targetsMonsters(multiSelectSetting.isSelected("Monsters"))
            .targetsAnimals(multiSelectSetting.isSelected("Animals"))
            .targetsVillagers(multiSelectSetting.isSelected("Villagers"));
    }
}
