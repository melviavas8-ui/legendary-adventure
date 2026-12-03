package klodovka.klaifmvp.prank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class BugPrankAnimation {

    private boolean pending;

    private long previous;

    private long until;

    public static final long DURATION_MS = 60000L;

    private final List<Bug> bugs = new ArrayList<>();

    private long requestedAt;

    public static final long REQUEST_TTL_MS = 60000L;

    public void start(long previous) {
        if (!this.active(previous)) {
            this.bugs.clear();
            Random random = new Random();
            for (int index = 0; index < 12; index++) {
                this.bugs.add(new Bug(random));
            }
            this.until = previous + 60000L;
            this.previous = previous;
        }
    }

    public boolean showWhenFocused(long previous, boolean var3) {
        if (this.pending && previous - this.requestedAt >= 60000L) {
            this.pending = false;
        }
        if (!var3) {
            return false;
        } else {
            if (this.pending) {
                this.pending = false;
                this.start(previous);
            }
            return this.active(previous);
        }
    }

    public void request(long requestedAt) {
        if (!this.active(requestedAt) && (!this.pending || requestedAt - this.requestedAt >= 60000L)) {
            this.pending = true;
            this.requestedAt = requestedAt;
        }
    }

    public List<Bug> advance(long previous, int var3, int var4) {
        if (this.active(previous) && var3 > 0 && var4 > 0) {
            float var5 = Math.clamp((float) (previous - this.previous) / 1000.0F, 0.0F, 0.05F);
            this.previous = previous;
            for (Bug bug : this.bugs) {
                float var8 = 0.65F + 0.35F * (float) Math.sin(bug.phase * 0.17);
                bug.phase += var5 * (10.0F + var8 * 13.0F);
                bug.angle = (float) (bug.angle + Math.sin(bug.phase * 0.13) * bug.turn * var5);
                bug.x = bug.x + (float) Math.cos(bug.angle) * bug.speed * var8 * var5 / var3;
                bug.y = bug.y + (float) Math.sin(bug.angle) * bug.speed * var8 * var5 / var4;
                if (bug.x < 0.0F || bug.x > 1.0F) {
                    bug.angle = (float) Math.PI - bug.angle;
                }
                if (bug.y < 0.0F || bug.y > 1.0F) {
                    bug.angle = -bug.angle;
                }
                bug.x = Math.clamp(bug.x, 0.0F, 1.0F);
                bug.y = Math.clamp(bug.y, 0.0F, 1.0F);
            }
            return List.copyOf(this.bugs);
        } else {
            this.clear();
            return List.of();
        }
    }

    public boolean active(long var1) {
        return !this.bugs.isEmpty() && var1 < this.until;
    }

    public void clear() {
        this.bugs.clear();
        this.until = this.previous = this.requestedAt = 0L;
        this.pending = false;
    }

    public static final class Bug {

        final float turn;

        public float phase;

        public final int shell;

        public final float size;

        public float x;

        public float y;

        public float angle;

        final float speed;

        Bug(Random random) {
            this.x = random.nextFloat();
            this.y = random.nextFloat();
            this.angle = random.nextFloat() * (float) (Math.PI * 2);
            this.phase = random.nextFloat() * 6.0F;
            this.speed = 32.0F + random.nextFloat() * 35.0F;
            this.turn = random.nextFloat() * 2.0F - 1.0F;
            this.size = 0.72F + random.nextFloat() * 0.5F;
            this.shell = new int[] { -9159392, -10275554, -7974869 }[random.nextInt(3)];
        }
    }
}
