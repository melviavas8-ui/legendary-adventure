package klodovka.klaifmvp.cosmetic;

public enum WingStyle {

    OBSIDIAN("solid"),
    INFERNO("solid"),
    GLACIER("solid"),
    ASTRAL("solid"),
    SERAPH("wings/materials"),
    BUTTERFLY("wings/materials"),
    MECHA("wings/materials"),
    REVENANT("wings/materials");

    public final String texture;

    // $VF: synthetic field
    public static WingStyle byName(String var0) {
        for (WingStyle wingStyle : values()) {
            if (wingStyle.name().equalsIgnoreCase(var0)) {
                return wingStyle;
            }
        }
        return OBSIDIAN;
    }

    private WingStyle(String texture) {
        this.texture = texture;
    }
}
