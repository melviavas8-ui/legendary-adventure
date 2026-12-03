package klodovka.klaifmvp.music;

public final class TrackIdentity {

    private String title = "";

    private long duration;

    private String key;

    private String artist = "";

    public String update(String var1, String var2, long var3) {
        String title = var1.strip();
        String artist = var2.strip();
        boolean var5 = this.title.equals(title) && this.artist.equals(artist);
        long duration = var3 > 0L ? var3 : (var5 ? this.duration : 0L);
        if (!var5 || this.key.isEmpty() || duration > 0L && this.duration > 0L && Math.abs(duration - this.duration) > 3000L) {
            this.key = title + "\n" + artist + "\n" + Math.round(duration / 1000.0);
        }
        this.title = title;
        this.artist = artist;
        this.duration = duration;
        return this.key;
    }

    public TrackIdentity() {
        this.key = "";
    }

    public long duration() {
        return this.duration;
    }
}
