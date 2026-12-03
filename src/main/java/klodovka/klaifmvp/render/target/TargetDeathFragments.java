package klodovka.klaifmvp.render.target;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer.Sprite;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class TargetDeathFragments {

    private static final int MAX_FRAGMENTS = 240;

    private final WorldSpriteRenderer renderer;

    private final List<Sprite> sprites;

    private final List<Fragment> fragments = new ArrayList<>();

    private final Random random;

    private void spawnFallback(LivingEntity entity, int var2, Vec3 vector, long bornAt) {
        AABB boundingBox = entity.getBoundingBox();
        for (int index = 0; index < 90; index++) {
            Vec3 vector2 = new Vec3(Mth.lerp(this.random.nextDouble(), boundingBox.minX, boundingBox.maxX), Mth.lerp(this.random.nextDouble(), boundingBox.minY, boundingBox.maxY), Mth.lerp(this.random.nextDouble(), boundingBox.minZ, boundingBox.maxZ));
            this.spawnFragment(vector2, vector, this.randomRange(0.025F, 0.07F), var2, bornAt, 0L, 1.0F, 1200L, 1200, 1.0F);
        }
    }

    private void spawnFragment(
        Vec3 vector, 
        Vec3 vector2, 
        float var3, 
        int var4, 
        long bornAt, 
        long holdMillis, 
        float var9, 
        long var10, 
        int var12, 
        float alphaScale) {
        Vec3 vector3 = vector.subtract(vector2);
        double var15 = Math.sqrt(vector3.x * vector3.x + vector3.z * vector3.z);
        double var17 = var15 > 1.0E-5 ? vector3.x / var15 : 0.0;
        double var19 = var15 > 1.0E-5 ? vector3.z / var15 : 0.0;
        float var21 = this.randomRange(0.35F, 1.15F) * var9;
        Fragment fragment = new Fragment();
        fragment.x = vector.x + this.randomRange(-0.025F, 0.025F);
        fragment.y = vector.y + this.randomRange(-0.025F, 0.025F);
        fragment.z = vector.z + this.randomRange(-0.025F, 0.025F);
        fragment.vx = var17 * var21 + this.randomRange(-0.24F, 0.24F);
        fragment.vy = this.randomRange(0.28F, 1.05F) + Math.max(0.0, vector3.y) * 0.04;
        fragment.vz = var19 * var21 + this.randomRange(-0.24F, 0.24F);
        fragment.halfSize = Math.min(0.18F, var3);
        fragment.color = Colors.withAlpha(var4, 255);
        fragment.bornAt = bornAt;
        fragment.holdMillis = holdMillis;
        fragment.lifeMillis = holdMillis + var10 + this.random.nextInt(Math.max(1, var12));
        fragment.alphaScale = alphaScale;
        fragment.phase = this.random.nextFloat() * (float) (Math.PI * 2);
        fragment.twinkleRate = this.randomRange(4.0F, 8.0F);
        this.fragments.add(fragment);
    }

    void clear() {
        this.fragments.clear();
        this.sprites.clear();
    }

    private void burst(
        List<Sprite> sprites, 
        LivingEntity entity, 
        int var3, 
        long bornAt, 
        int var6, 
        long holdMillis, 
        float var9, 
        float var10, 
        float var11, 
        float var12, 
        long var13, 
        int var15, 
        float alphaScale) {
        this.fragments.clear();
        Vec3 vector = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
        if (sprites.isEmpty()) {
            this.spawnFallback(entity, var3, vector, bornAt);
        } else {
            int var18 = Math.max(1, (int) Math.ceil((double) sprites.size() / var6));
            int var19 = (sprites.size() + var18 - 1) / var18;
            int var20 = Math.max(1, Math.min(3, var6 / var19));
            for (int index = 0; index < sprites.size() && this.fragments.size() < var6; index += var18) {
                Sprite sprite = (Sprite) sprites.get(index);
                for (int index2 = 0; index2 < var20 && this.fragments.size() < var6; index2++) {
                    this.spawnFragment(
                        sprite.position(), 
                        vector, 
                        Math.max(var9, sprite.halfSize() * this.randomRange(var10, var11)), 
                        sprite.color(), 
                        bornAt, 
                        holdMillis, 
                        var12, 
                        var13, 
                        var15, 
                        alphaScale);
                }
            }
        }
    }

    TargetDeathFragments() {
        this(false);
    }

    void burst(List<Sprite> sprites, LivingEntity entity, int var3, long bornAt) {
        this.burst(sprites, entity, var3, bornAt, 240, 0L, 0.018F, 0.18F, 0.42F, 1.0F, 1200L, 1200, 1.0F);
    }

    private float randomRange(float var1, float var2) {
        return var1 + (var2 - var1) * this.random.nextFloat();
    }

    TargetDeathFragments(boolean var1) {
        this.sprites = new ArrayList<>();
        this.random = new Random();
        this.renderer = var1 ? WorldSpriteRenderer.softGlow() : new WorldSpriteRenderer();
    }

    void render(float var1, long var2) {
        this.sprites.clear();
        var iterator = this.fragments.iterator();
        while (iterator.hasNext()) {
            Fragment fragment = (Fragment) iterator.next();
            long var6 = var2 - fragment.bornAt;
            if (var6 >= fragment.lifeMillis) {
                iterator.remove();
            } else {
                fragment.phase = fragment.phase + fragment.twinkleRate * var1;
                if (var6 >= fragment.holdMillis) {
                    float var8 = (float) Math.exp(-1.65F * var1);
                    fragment.vx *= var8;
                    fragment.vz *= var8;
                    fragment.vy += 0.22F * var1;
                    fragment.vx = fragment.vx + Math.cos(fragment.phase) * 0.045F * var1;
                    fragment.vz = fragment.vz + Math.sin(fragment.phase * 0.87F) * 0.045F * var1;
                    fragment.x = fragment.x + fragment.vx * var1;
                    fragment.y = fragment.y + fragment.vy * var1;
                    fragment.z = fragment.z + fragment.vz * var1;
                }
                long var18 = Math.max(0L, var6 - fragment.holdMillis);
                long var10 = Math.max(1L, fragment.lifeMillis - fragment.holdMillis);
                float var12 = Mth.clamp((float) var18 / (float) var10, 0.0F, 1.0F);
                float var13 = Mth.clamp((float) var6 / 90.0F, 0.0F, 1.0F);
                float var14 = (1.0F - var12) * (1.0F - var12);
                float var15 = 0.72F + 0.28F * (float) Math.sin(fragment.phase);
                float var16 = var13 * var14 * var15 * fragment.alphaScale;
                float halfSize = fragment.halfSize * (1.0F + var12 * 0.65F);
                this.sprites.add(new Sprite(new Vec3(fragment.x, fragment.y, fragment.z), halfSize, Colors.multiplyAlpha(fragment.color, var16)));
            }
        }
        this.renderer.render(this.sprites, 1.65F, true);
    }

    static final class Fragment {

        float halfSize;

        double vx;

        long bornAt;

        float twinkleRate;

        double x;

        long holdMillis;

        float phase;

        double z;

        double vy;

        double vz;

        int color;

        long lifeMillis;

        double y;

        float alphaScale;

        private Fragment() {
        }
    }
}
