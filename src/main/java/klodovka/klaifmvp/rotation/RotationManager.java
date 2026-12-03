package klodovka.klaifmvp.rotation;

import lombok.Generated;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class RotationManager implements MinecraftAccess {

    private static boolean active;

    private static float freePitch;

    private static float serverPitch;

    private static float lastHeadYaw;

    private static float serverYaw;

    private static float lastBodyYaw;

    private static float lastPitch;

    private static final float MOUSE_TURN_SCALE = 0.15F;

    private static boolean disengaging;

    private static float lastYaw;

    private static boolean clientOnly;

    private static float freeYaw;

    private static boolean hasLastAngle;

    public static void setRotation(float var0, float var1) {
        LocalPlayer player = mc.player;
        if (player != null) {
            if (!active) {
                freeYaw = player.getYRot();
                freePitch = player.getXRot();
                serverYaw = player.getYRot();
                serverPitch = player.getXRot();
                active = true;
            }
            float var3 = Mth.clamp(var1, -90.0F, 90.0F);
            float var4 = Mth.wrapDegrees(var0 - serverYaw);
            float var5 = var3 - serverPitch;
            double var6 = mc.options.sensitivity().get();
            double var8 = var6 * 0.6 + 0.2;
            double var10 = var8 * var8 * var8 * 1.2;
            if (var10 >= 1.0E-4) {
                var4 = (float) (Math.round(var4 / var10) * var10);
                var5 = (float) (Math.round(var5 / var10) * var10);
            }
            apply(var4, var5);
        }
    }

    public static void setFreePitch(float freePitch2) {
        freePitch = freePitch2;
    }

    public static void beginClientOnly() {
        LocalPlayer player = mc.player;
        if (player != null && (!active || !clientOnly)) {
            if (active) {
                clearToFreeLook();
            }
            freeYaw = player.getYRot();
            freePitch = player.getXRot();
            serverYaw = player.getYRot();
            serverPitch = player.getXRot();
            active = true;
            clientOnly = true;
            disengaging = false;
            hasLastAngle = false;
        }
    }

    public static void setFreeYaw(float freeYaw2) {
        freeYaw = freeYaw2;
    }

    @Generated
    public static float getFreePitch() {
        return freePitch;
    }

    public static void rotateTo(LocalPlayer player, Entity entity) {
        Vec3 vector = entity.getEyePosition().subtract(player.getEyePosition());
        double var3 = Math.sqrt(vector.x * vector.x + vector.z * vector.z);
        float var5 = (float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0F;
        float var6 = (float) (-Math.toDegrees(Math.atan2(vector.y, var3)));
        setRotation(var5, var6);
    }

    public static void disengage() {
        beginDisengage();
    }

    @Generated
    public static boolean isDisengaging() {
        return disengaging;
    }

    public static boolean onMouseTurn(double var0, double var2) {
        if (!active) {
            return false;
        } else {
            freeYaw += (float) var0 * 0.15F;
            freePitch = Mth.clamp(freePitch + (float) var2 * 0.15F, -90.0F, 90.0F);
            return true;
        }
    }

    public static void rotateToPosition(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.getEyePosition());
        double var3 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
        float var5 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
        float var6 = (float) (-Math.toDegrees(Math.atan2(vector2.y, var3)));
        setRotation(var5, var6);
    }

    @Generated
    public static boolean isActive() {
        return active;
    }

    public static void apply(float var0, float var1) {
        LocalPlayer player = mc.player;
        if (player != null) {
            if (!active) {
                freeYaw = player.getYRot();
                freePitch = player.getXRot();
                serverYaw = player.getYRot();
                serverPitch = player.getXRot();
                active = true;
            }
            rememberRenderAngles(player);
            disengaging = false;
            serverYaw += var0;
            serverPitch = Mth.clamp(serverPitch + var1, -90.0F, 90.0F);
            player.setYRot(serverYaw);
            player.setXRot(serverPitch);
            player.yHeadRot = serverYaw;
            player.yBodyRot = serverYaw;
        }
    }

    public static float getFovToEntity(LocalPlayer player, Entity entity) {
        double var2 = entity.getX() - player.getX();
        double var4 = entity.getZ() - player.getZ();
        float var6 = (float) (Math.toDegrees(Math.atan2(var4, var2)) - 90.0);
        float var7 = Mth.wrapDegrees(var6 - (active ? serverYaw : player.getYRot()));
        return Math.abs(var7);
    }

    public static void tickDisengage() {
        if (disengaging && active) {
            if (clientOnly) {
                clearToFreeLook();
            } else {
                LocalPlayer player = mc.player;
                if (player == null) {
                    clear();
                } else {
                    float var1 = Mth.wrapDegrees(freeYaw - serverYaw);
                    float var2 = freePitch - serverPitch;
                    if (Math.abs(var1) < 0.5F && Math.abs(var2) < 0.5F) {
                        player.setYRot(freeYaw);
                        player.setXRot(freePitch);
                        player.yHeadRot = freeYaw;
                        player.yBodyRot = freeYaw;
                        clear();
                    } else {
                        rememberRenderAngles(player);
                        serverYaw += var1 * 0.35F;
                        serverPitch = Mth.clamp(serverPitch + var2 * 0.35F, -90.0F, 90.0F);
                        player.setYRot(serverYaw);
                        player.setXRot(serverPitch);
                        player.yHeadRot = serverYaw;
                        player.yBodyRot = serverYaw;
                    }
                }
            }
        }
    }

    @Generated
    public static boolean isClientOnly() {
        return clientOnly;
    }

    public static void clearToFreeLook() {
        clear();
    }

    public static void syncFreeLook(float freeYaw2, float freePitch2) {
        if (!active) {
            freeYaw = freeYaw2;
            freePitch = freePitch2;
        }
    }

    private static void rememberRenderAngles(LocalPlayer player) {
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
        lastHeadYaw = player.yHeadRot;
        lastBodyYaw = player.yBodyRot;
        hasLastAngle = true;
    }

    public static void snapToTargetAndClear() {
        LocalPlayer player = mc.player;
        active = false;
        clientOnly = false;
        disengaging = false;
        hasLastAngle = false;
        if (player != null) {
            serverYaw = player.getYRot();
            serverPitch = player.getXRot();
            freeYaw = player.getYRot();
            freePitch = player.getXRot();
        }
    }

    @Generated
    public static float getServerPitch() {
        return serverPitch;
    }

    public static void setActive(boolean active2) {
        LocalPlayer player = mc.player;
        if (active2 && !active && player != null) {
            freeYaw = player.getYRot();
            freePitch = player.getXRot();
            serverYaw = player.getYRot();
            serverPitch = player.getXRot();
        }
        active = active2;
    }

    public static void beginDisengage() {
        if (active) {
            disengaging = true;
            tickDisengage();
        }
    }

    public static void clear() {
        LocalPlayer player = mc.player;
        if (player != null && active) {
            player.setYRot(freeYaw);
            player.setXRot(freePitch);
            player.yRotO = freeYaw;
            player.xRotO = freePitch;
            player.yHeadRot = freeYaw;
            player.yBodyRot = freeYaw;
            player.yHeadRotO = freeYaw;
            player.yBodyRotO = freeYaw;
        }
        active = false;
        clientOnly = false;
        disengaging = false;
        hasLastAngle = false;
        if (player != null) {
            serverYaw = freeYaw;
            serverPitch = freePitch;
        }
    }

    @Generated
    public static float getServerYaw() {
        return serverYaw;
    }

    @Generated
    public static float getFreeYaw() {
        return freeYaw;
    }

    public static void applyRenderInterpolation() {
        if (active && hasLastAngle) {
            LocalPlayer player = mc.player;
            if (player == null) {
                hasLastAngle = false;
            } else {
                player.yRotO = lastYaw;
                player.xRotO = lastPitch;
                player.yHeadRotO = lastHeadYaw;
                player.yBodyRotO = lastBodyYaw;
            }
        }
    }

    private RotationManager() {
    }
}
