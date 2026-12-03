package klodovka.klaifmvp.module;

import lombok.Generated;

public enum ModuleCategory {

    COMBAT("Combat"),
    MOVEMENT("Movement"),
    VISUAL("Visual"),
    PLAYER("Player"),
    MISC("Misc"),
    PVE("PVE");

    private final String displayName;

    @Generated
    public String getDisplayName() {
        return this.displayName;
    }

    private ModuleCategory(String displayName) {
        this.displayName = displayName;
    }
}
