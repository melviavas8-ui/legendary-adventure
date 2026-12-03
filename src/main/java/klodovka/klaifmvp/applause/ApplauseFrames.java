package klodovka.klaifmvp.applause;

public final class ApplauseFrames {

    private ApplauseFrames() {
    }

    public record Frame(float weight, float closure, float facing) {
    }
}
