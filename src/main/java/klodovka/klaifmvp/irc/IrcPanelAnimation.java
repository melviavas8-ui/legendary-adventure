package klodovka.klaifmvp.irc;

final class IrcPanelAnimation {

    private final float[] from = new float[] { 1.0F, 0.0F, 0.0F };

    private Mode target;

    private float elapsed;

    private Exit exit;

    private final float[] weights = new float[] { 1.0F, 0.0F, 0.0F };

    float progress() {
        return this.elapsed / 0.34F;
    }

    float voice() {
        return this.weights[1] + this.weights[2];
    }

    void show(Mode target, Exit exit) {
        if (target != this.target) {
            System.arraycopy(this.weights, 0, this.from, 0, this.weights.length);
            this.target = target;
            this.exit = exit;
            this.elapsed = 0.0F;
        }
    }

    IrcPanelAnimation() {
        this.target = Mode.TEXT;
        this.exit = Exit.NORMAL;
        this.elapsed = 0.34F;
    }

    void reset() {
        this.target = Mode.TEXT;
        this.exit = Exit.NORMAL;
        this.elapsed = 0.34F;
        this.weights[0] = this.from[0] = 1.0F;
        this.weights[1] = this.weights[2] = this.from[1] = this.from[2] = 0.0F;
    }

    Exit exit() {
        return this.exit;
    }

    void tick(float var1) {
        this.elapsed = Math.min(0.34F, this.elapsed + Math.max(0.0F, var1));
        float var2 = this.progress();
        float var3 = var2 * var2 * (3.0F - 2.0F * var2);
        for (int index = 0; index < this.weights.length; index++) {
            this.weights[index] = this.from[index] + ((index == this.target.ordinal() ? 1 : 0) - this.from[index]) * var3;
        }
    }

    float weight(Mode mode) {
        return this.weights[mode.ordinal()];
    }

    boolean leaving() {
        return this.target == Mode.TEXT && this.voice() > 0.001F;
    }

    static enum Exit {

        NORMAL, DELETE, SEND
    }

    static enum Mode {

        TEXT, RECORD, PREVIEW
    }
}
