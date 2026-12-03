package klodovka.klaifmvp.cosmetic;

public enum HatStyle {

    PIG, PANDA, SHEEP, FROG, CROWN;

    public String texture() {
        return "cosmetics/solid.png";
    }

    public static HatStyle byName(String var0) {
        for (HatStyle hatStyle : values()) {
            if (hatStyle.name().equalsIgnoreCase(var0)) {
                return hatStyle;
            }
        }
        return FROG;
    }
}
