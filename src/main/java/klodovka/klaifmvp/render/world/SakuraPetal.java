package klodovka.klaifmvp.render.world;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

record SakuraPetal(Vec3 origin, double born, float phase, float size, float speed, float life) {

    Vec3 position(double var1) {
        double var3 = var1 - this.born;
        return this.origin.add(var3 * 0.13 + Math.sin(var3 * 1.9 + this.phase) * 0.48, -var3 * this.speed + Math.sin(var3 * 2.3 + this.phase) * 0.065, var3 * 0.07 + Math.cos(var3 * 1.5 + this.phase) * 0.38);
    }

    float opacity(double var1) {
        double var3 = var1 - this.born;
        return (float) Math.clamp(Math.min(var3 / 0.65, (this.life - var3) / 1.2), 0.0, 1.0);
    }

    static Vector3f surface(float var0, float var1, Vector3f vector) {
        float var3 = (float) Math.max(0.0, Math.sin(Math.PI * var1));
        float var4 = (float) Math.pow(var3, 0.7) * 0.095F;
        return vector.set(var0 * var4, (0.032F * var0 * var0 - 0.012F * (1.0F - var0 * var0)) * var3 + 0.048F * var1 * var1, (var1 - 0.5F) * 0.25F);
    }
}
