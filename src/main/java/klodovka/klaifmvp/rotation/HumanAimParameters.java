package klodovka.klaifmvp.rotation;

public class HumanAimParameters {

    private final double fittsA;

    public static HumanAimParameters DEFAULT = new HumanAimParameters(100.0, 150.0, 1.0, 0.3);

    private final double jitterAmount;

    private final double fittsB;

    private final double overshootProbability;

    public double getOvershootProbability() {
        return this.overshootProbability;
    }

    public double getJitterAmount() {
        return this.jitterAmount;
    }

    public double getFittsB() {
        return this.fittsB;
    }

    public HumanAimParameters(double fittsA, double fittsB, double jitterAmount, double overshootProbability) {
        this.fittsA = fittsA;
        this.fittsB = fittsB;
        this.jitterAmount = jitterAmount;
        this.overshootProbability = overshootProbability;
    }

    public double getFittsA() {
        return this.fittsA;
    }
}
