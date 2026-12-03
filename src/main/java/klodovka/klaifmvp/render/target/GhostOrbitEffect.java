package klodovka.klaifmvp.render.target;

import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.GhostTrailRenderer;
import klodovka.klaifmvp.render.world.OrbitTrailHistory;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class GhostOrbitEffect {

    private LivingEntity lastTarget;

    private float visibility;

    private static final double ORBIT_RADIUS = 0.65;

    private final GhostTrailRenderer renderer;

    private long lastFrameNanos;

    private static final double ORBIT_SPEED = 5.711986642890532;

    private final OrbitTrailHistory motion = new OrbitTrailHistory();

    public void render(LivingEntity lastTarget, float var2, int var3, boolean var4) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && (this.lastTarget == null || this.lastTarget.level() == level)) {
            long lastFrameNanos = System.nanoTime();
            double var8 = this.lastFrameNanos == 0L ? 0.016666666666666666 : (lastFrameNanos - this.lastFrameNanos) / 1.0E9;
            this.lastFrameNanos = lastFrameNanos;
            boolean var10 = lastTarget != null && lastTarget.level() == level && lastTarget.isAlive() && !lastTarget.isRemoved();
            if (var10 && lastTarget != this.lastTarget) {
                this.motion.reset();
                this.lastTarget = lastTarget;
                this.visibility = 0.0F;
            }
            float var11 = var10 ? 1.0F : 0.0F;
            this.visibility = this.visibility + (var11 - this.visibility) * (float) (1.0 - Math.exp(-Math.min(var8, 0.1) * 14.0));
            if (this.lastTarget == null || !var10 && this.visibility < 0.004F) {
                if (this.lastTarget != null) {
                    this.reset();
                }
            } else {
                Vec3 vector = WorldProjection.interpolatedPosition(this.lastTarget, var2);
                this.motion.update(var8, vector.x, vector.y, vector.z, this.lastTarget.getBbHeight(), 0.65, 5.711986642890532);
                int var13 = var4 ? HurtFlashColors.blend(var3, this.lastTarget, 1.0F) : var3;
                this.renderer.render(this.motion, Colors.multiplyAlpha(var13, this.visibility));
            }
        } else {
            this.reset();
        }
    }

    public void reset() {
        this.lastTarget = null;
        this.lastFrameNanos = 0L;
        this.visibility = 0.0F;
        this.motion.reset();
        this.renderer.release();
    }

    public GhostOrbitEffect() {
        this.renderer = new GhostTrailRenderer();
    }
}
