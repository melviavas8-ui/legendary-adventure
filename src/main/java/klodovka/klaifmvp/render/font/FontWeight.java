package klodovka.klaifmvp.render.font;

public enum FontWeight {

    REGULAR(400, 0.0F), REGULAR_TRACKED(400, 0.015F), MEDIUM(500, 0.015F), SEMIBOLD(600, 0.015F);

    // $VF: synthetic field
    private final int weight;

    private final float letterSpacingEm;

    private FontWeight(int weight, float letterSpacingEm) {
        this.weight = weight;
        this.letterSpacingEm = letterSpacingEm;
    }

    public float letterSpacingEm() {
        return this.letterSpacingEm;
    }

    public int weight() {
        return this.weight;
    }
}
