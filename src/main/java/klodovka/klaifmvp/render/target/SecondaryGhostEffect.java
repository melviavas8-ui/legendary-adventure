package klodovka.klaifmvp.render.target;

import java.util.ArrayList;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.TextureRegistry.Shader;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer.Sprite;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class SecondaryGhostEffect {

    private final WorldSpriteRenderer renderer = WorldSpriteRenderer.texturedSprites(Shader.GHOST_GLOW);

    private static final double NANOS_PER_UNIT = 4000000.0;

    private long frame;

    private LivingEntity target;

    private static final double SCALE = 1.5;

    private final ArrayList<Sprite> sprites = new ArrayList<>(108);

    private static final int GHOSTS = 4;

    private static final int SEGMENTS = 9;

    private static final double RADIUS = 0.45;

    private final long start = System.nanoTime();

    private float alpha;

    private static int gradient(int var0, int var1, double var2, int var4) {
        double var5 = (var2 + var4) % 360.0;
        if (var5 < 0.0) {
            var5 += 360.0;
        }
        if (var5 >= 180.0) {
            var5 = 360.0 - var5;
        }
        return Colors.lerp(var0, var1, (float) (var5 / 180.0));
    }

    public void reset() {
        this.target = null;
        this.frame = 0L;
        this.alpha = 0.0F;
        this.sprites.clear();
    }

    public void render(LivingEntity target, float var2, int var3, int var4, boolean var5) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && (this.target == null || this.target.level() == level)) {
            long frame = System.nanoTime();
            float var9 = this.frame == 0L ? 0.016666668F : Math.min(0.05F, (float) (frame - this.frame) / 1.0E9F);
            this.frame = frame;
            boolean var10 = target != null && target.level() == level && target.isAlive() && !target.isRemoved();
            if (var10) {
                this.target = target;
            }
            this.alpha = this.alpha + ((var10 ? 1.0F : 0.0F) - this.alpha) * (1.0F - (float) Math.exp(-var9 * (var10 ? 10.0F : 7.0F)));
            if (this.target != null && !(this.alpha < 0.005F)) {
                Vec3 vector = WorldProjection.interpolatedPosition(this.target, var2).add(0.0, this.target.getBbHeight() * 0.5, 0.0);
                double var12 = Math.max(0L, frame - this.start) / 4000000.0;
                int var14 = var5 ? HurtFlashColors.blend(var3, this.target, 1.0F) : var3;
                int var15 = var5 ? HurtFlashColors.blend(var4, this.target, 1.0F) : var4;
                this.sprites.clear();
                for (int index = 0; index < 4; index++) {
                    for (int index2 = 0; index2 < 9; index2++) {
                        float var18 = index2 / 8.0F;
                        float halfSize = (0.55F * (1.0F - var18) + 0.2F * var18) * 0.5F * 1.5F;
                        double var20 = 0.2 * (var12 - index * 125.0 - index2 * 10.0) / 15.0 % (Math.PI * 2);
                        double var22 = switch(index) {
                            case 0 ->
                                index2 * 0.045 + 0.35;
                            case 1, 3 ->
                                -index2 * 0.045 - 0.35;
                            default ->
                                index2 * 0.045;
                        };
                        Vec3 vector2 = vector.add(-Math.cos(var20) * 0.45 * 1.5, var22 * 1.5, Math.sin(var20) * 0.45 * 1.5);
                        int color = Colors.multiplyAlpha(gradient(var14, var15, var12, index2 * 25), this.alpha);
                        this.sprites.add(new Sprite(vector2, halfSize, color));
                        int color2 = Colors.multiplyAlpha(Colors.lerp(color, Colors.withAlpha(-1, Colors.alpha(color)), 0.2F), 0.35F);
                        this.sprites.add(new Sprite(vector2, halfSize * 0.25F, color2));
                        this.sprites.add(new Sprite(vector2, halfSize, Colors.multiplyAlpha(color2, 0.2F)));
                    }
                }
                this.renderer.render(this.sprites, 1.0F, true);
            } else {
                if (!var10) {
                    this.target = null;
                }
            }
        } else {
            this.reset();
        }
    }
}
