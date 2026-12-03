package klodovka.klaifmvp.dance;

public enum DanceStyle {

    MOGU("mogu", "Я тебя могну", 1.2F, 14.1F, false),
    SIX_SEVEN("six_seven", "67", 1.21F, 1.21F, true),
    FLOSS("floss", "Floss", 1.6F, 6.4F, true),
    CHEKUNTSOV("chekuntsov", "Чекунцов", 3.9F, 11.7F, true),
    BACKFLIP("backflip", "Сальтуха", 1.5F, 1.5F, true),
    TWERK("twerk", "Твёрк", 1.1F, 0.0F, false);

    private volatile DanceClip clip;

    public final boolean musicLoops;

    static final float SYNC_TOLERANCE = 0.01F;

    public final float period;

    public final String id;

    public final String title;

    // $VF: synthetic field
    public final float music;

    public Pose pose(float var1) {
        DanceClip clip = this.clip;
        if (clip == null) {
            synchronized (this) {
                clip = this.clip;
                if (clip == null) {
                    clip = DanceClip.load(this.id);
                    this.clip = clip;
                }
            }
        }
        if (!Float.isFinite(var1)) {
            var1 = 0.0F;
        }
        return clip.sample(var1 / this.period);
    }

    public static DanceStyle byId(String var0) {
        for (DanceStyle danceStyle : values()) {
            if (danceStyle.id.equals(var0)) {
                return danceStyle;
            }
        }
        return null;
    }

    public boolean musicSynced() {
        return this.musicLoops && Math.abs(this.music - Math.round(this.music / this.period) * this.period) < 0.01F;
    }

    private DanceStyle(String id, String title, float period, float music, boolean musicLoops) {
        this.id = id;
        this.title = title;
        this.period = period;
        this.music = music;
        this.musicLoops = musicLoops;
    }

    public record Joint(float x, float y, float z, float bend, float wrist) {

        public Joint(float x, float y, float z, float bend) {
            this(x, y, z, bend, 0.0F);
        }
    }

    public record Pose(Joint leftArm, Joint rightArm, Joint leftLeg, Joint rightLeg, Joint body, Joint head, float rootX, float bounce, float rootZ, float hipDrop) {
    }
}
