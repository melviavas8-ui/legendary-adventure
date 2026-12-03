package klodovka.klaifmvp.dance;

import klodovka.klaifmvp.dance.DanceStyle.Joint;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class DanceFootSolver {

    private DanceFootSolver() {
    }

    static Joint solve(float var0, float var1, float var2, float var3, float var4, float var5) {
        float var6 = var0 - var3;
        float var7 = 12.0F - var4 - var1;
        float var8 = var2 - var5;
        float var9 = (float) Math.sqrt(var6 * var6 + var7 * var7 + var8 * var8);
        float bend = 2.0F * (float) Math.acos(Math.clamp(var9 / 12.0F, 0.0F, 1.0F));
        float x = (float) Math.atan2(var8, Math.hypot(var6, var7)) - bend / 2.0F;
        float z = (float) Math.atan2(-var6, var7);
        return new Joint(x, 0.0F, z, bend);
    }

    static Joint solve(float var0, float var1, float var2, float var3, float var4, float var5, float var6) {
        if (var6 == 0.0F) {
            return solve(var0, var1, var2, var3, var4, var5);
        } else {
            float var7 = var0 - var3;
            float var8 = var2 - var5;
            float var9 = (float) Math.cos(var6);
            float var10 = (float) Math.sin(var6);
            Joint joint = solve(var9 * var7 - var10 * var8, var1, var10 * var7 + var9 * var8, 0.0F, var4, 0.0F);
            Vector3f eulerAnglesZYX = new Quaternionf().rotationY(var6)
                .rotateZ(joint.z())
                .rotateX(joint.x())
                .getEulerAnglesZYX(new Vector3f());
            return new Joint(eulerAnglesZYX.x, eulerAnglesZYX.y, eulerAnglesZYX.z, joint.bend());
        }
    }
}
