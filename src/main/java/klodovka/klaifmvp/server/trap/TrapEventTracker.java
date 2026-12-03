package klodovka.klaifmvp.server.trap;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class TrapEventTracker {

    private final List<Change> pending = new ArrayList<>();

    private long tick;

    private final List<Timer> timers;

    private final List<Sound> sounds = new ArrayList<>();

    private boolean consumeDragon(double var1, double var3, double var5) {
        for (Sound sound : this.sounds) {
            if (!sound.used && sound.kind == 2 && sound.near(var1, var3, var5)) {
                sound.used = true;
                return true;
            }
        }
        return false;
    }

    public void reset() {
        this.pending.clear();
        this.sounds.clear();
        this.timers.clear();
    }

    public void change(Change change) {
        this.pending.add(change);
    }

    public void tick(Predicate<Pos> predicate) {
        this.tick++;
        this.sounds.removeIf(sound -> sound.used || this.tick - sound.tick > 60L);
        ArrayList<Cluster> clusters = new ArrayList();
        for (Change change : this.pending) {
            Cluster cluster = null;
            for (Cluster cluster2 : clusters) {
                if (cluster2.accepts(change.pos)) {
                    cluster = cluster2;
                    break;
                }
            }
            if (cluster == null) {
                cluster = new Cluster();
                clusters.add(cluster);
            }
            cluster.add(change);
        }
        this.pending.clear();
        for (Cluster cluster3 : clusters) {
            this.accept(cluster3);
        }
        for (Timer timer : this.timers) {
            long var12 = this.tick - timer.start;
            if (var12 >= timer.duration || var12 >= 6L && !timer.samples.isEmpty() && timer.samples.stream().allMatch(predicate)) {
                timer.expired = true;
            }
        }
        this.timers.removeIf(timer2 -> timer2.expired && timer2.alpha <= 0.02F);
    }

    public TrapEventTracker() {
        this.timers = new ArrayList<>();
    }

    public List<Timer> timers() {
        return List.copyOf(this.timers);
    }

    private void accept(Cluster cluster) {
        if (cluster.count >= 40 && cluster.structure) {
            double var2 = (cluster.minX + cluster.maxX) / 2.0;
            double var4 = (cluster.minY + cluster.maxY) / 2.0;
            double var6 = (cluster.minZ + cluster.maxZ) / 2.0;
            Sound sound = null;
            Sound sound2 = null;
            for (Sound sound3 : this.sounds) {
                if (!sound3.used && sound3.near(var2, var4, var6)) {
                    if (sound3.kind == 2) {
                        if (sound2 == null || sound3.tick > sound2.tick) {
                            sound2 = sound3;
                        }
                    } else if (sound == null || sound3.tick > sound.tick) {
                        sound = sound3;
                    }
                }
            }
            Sound sound4 = sound != null ? sound : sound2;
            if (sound4 != null || cluster.marker || cluster.dragon) {
                if (sound4 != null) {
                    sound4.used = true;
                }
                boolean var25 = cluster.dragon || sound4 != null && sound4.kind == 2 || this.consumeDragon(var2, var4, var6);
                int var12 = cluster.maxY - cluster.minY + 1;
                int var13 = cluster.maxX - cluster.minX + 1;
                int var14 = cluster.maxZ - cluster.minZ + 1;
                int duration = cluster.trap ? (var25 ? 600 : 300) : ((var12 >= var13 || var12 >= var14) && var12 > 3 ? 400 : 1200);
                double x = var2 + 0.5;
                double y = cluster.maxY + 1.3;
                double z = var6 + 0.5;
                for (Timer timer : this.timers) {
                    if (timer.trap == cluster.trap && 
                        Math.abs(timer.x - x) <= 3.0 && 
                        Math.abs(timer.y - y) <= 4.0 && 
                        Math.abs(timer.z - z) <= 3.0 && 
                        this.tick - timer.start < 40L) {
                        return;
                    }
                }
                this.timers.add(new Timer(cluster.trap, x, y, z, this.tick, duration, cluster.samples));
            }
        }
    }

    public long tickCount() {
        return this.tick;
    }

    public void sound(int kind, double x, double y, double z) {
        this.sounds.add(new Sound(kind, x, y, z, this.tick));
    }

    public record Change(Pos pos, boolean terrain, boolean dragon, boolean marker, boolean trap) {
    }

    static final class Cluster {

        int count;

        boolean marker;

        int maxZ;

        final List<Pos> samples;

        int minX = Integer.MAX_VALUE;

        int minY = Integer.MAX_VALUE;

        int maxX;

        int maxY;

        boolean dragon;

        boolean trap;

        boolean structure;

        int minZ = Integer.MAX_VALUE;

        void add(Change change) {
            Pos pos = change.pos;
            this.minX = Math.min(this.minX, pos.x);
            this.minY = Math.min(this.minY, pos.y);
            this.minZ = Math.min(this.minZ, pos.z);
            this.maxX = Math.max(this.maxX, pos.x);
            this.maxY = Math.max(this.maxY, pos.y);
            this.maxZ = Math.max(this.maxZ, pos.z);
            this.count++;
            this.structure = this.structure | !change.terrain;
            this.dragon = this.dragon | change.dragon;
            this.marker = this.marker | change.marker;
            this.trap = this.trap | change.trap;
            if (this.samples.size() < 8 && this.count % 5 == 1) {
                this.samples.add(pos);
            }
        }

        boolean accepts(Pos pos) {
            return pos.x >= this.minX - 3 && 
                pos.x <= this.maxX + 3 && 
                pos.y >= this.minY - 3 && 
                pos.y <= this.maxY + 3 && 
                pos.z >= this.minZ - 3 && 
                pos.z <= this.maxZ + 3;
        }

        private Cluster() {
            this.maxX = Integer.MIN_VALUE;
            this.maxY = Integer.MIN_VALUE;
            this.maxZ = Integer.MIN_VALUE;
            this.samples = new ArrayList<>();
        }
    }

    public record Pos(int x, int y, int z) {
    }

    static final class Sound {

        final long tick;

        boolean used;

        final double x;

        final double y;

        final int kind;

        final double z;

        boolean near(double var1, double var3, double var5) {
            return (this.x - var1) * (this.x - var1) + (this.y - var3) * (this.y - var3) + (this.z - var5) * (this.z - var5) <= 484.0;
        }

        Sound(int kind, double x, double y, double z, long tick) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.tick = tick;
        }
    }

    public static final class Timer {

        public final int duration;

        public float alpha;

        public final double z;

        public final boolean trap;

        public final long start;

        public final double y;

        public final List<Pos> samples;

        public final double x;

        public boolean expired;

        public double labelY() {
            return this.y + (this.trap ? (this.duration >= 600 ? -8.0 : -5.4) : (this.duration >= 1200 ? -1.0 : -3.7));
        }

        public int seconds(long var1) {
            return (int) Math.ceil(Math.max(0L, this.duration - (var1 - this.start)) / 20.0);
        }

        Timer(boolean trap, double x, double y, double z, long start, int duration, List<Pos> posList) {
            this.trap = trap;
            this.x = x;
            this.y = y;
            this.z = z;
            this.start = start;
            this.duration = duration;
            this.samples = List.copyOf(posList);
        }
    }
}
