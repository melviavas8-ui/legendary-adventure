package klodovka.klaifmvp.render.world;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public final class StormWeather {

    private static ClientLevel level;

    private static int boltCooldown = 140;

    private static RainLoop rainLoop;

    private static boolean weatherBypass;

    private static float rain;

    private static int boltInterval = 140;

    private static float previousPresence;

    private static int thunderSoundCooldown;

    private static float boltX;

    private static final SoundEvent RAIN_SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:storm.rain"));

    private static float boltZ;

    private static float presence;

    private static float flashPower;

    private static final Identifier[] THUNDER_SOUNDS = new Identifier[] { Identifier.parse("daamky:storm.thunder_1"), Identifier.parse("daamky:storm.thunder_2"), Identifier.parse("daamky:storm.thunder_3"), Identifier.parse("daamky:storm.thunder_4") };

    private static float previousRain;

    private static float boltNormalX;

    private static final float LIGHTNING_TIME_SCALE = 0.5F;

    private static long flashStart;

    private static float previousWet;

    private static float boltY;

    private static float boltNormalZ;

    private static int lastThunder = -1;

    private static float wet;

    private static float boltSeed;

    public static boolean visible() {
        return presence > 5.0E-4F || previousPresence > 5.0E-4F;
    }

    public static float boltX() {
        return boltX;
    }

    public static float wetness(float var0) {
        return Mth.lerp(var0, previousWet, wet);
    }

    public static float wetness() {
        return wetness(partial());
    }

    public static float rainLevel(float var0, float var1) {
        float var2 = Mth.lerp(var1, previousPresence, presence);
        return Mth.lerp(var2, var0, rainDisabled() ? 0.0F : Mth.lerp(var1, previousRain, rain));
    }

    private static float approach(float var0, float var1, float var2) {
        return var0 < var1 ? Math.min(var1, var0 + var2) : Math.max(var1, var0 - var2);
    }

    public static float boltY() {
        return boltY;
    }

    public static float boltNormalX() {
        return boltNormalX;
    }

    public static float thunderLevel(float var0, float var1) {
        float var2 = Mth.lerp(var1, previousPresence, presence);
        return Mth.lerp(var2, var0, Mth.lerp(var1, previousRain, rain));
    }

    public static float boltNormalZ() {
        return boltNormalZ;
    }

    public static boolean weatherBypass() {
        return weatherBypass;
    }

    public static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    public static float rain() {
        return rain(partial());
    }

    public static void weatherBypass(boolean weatherBypass2) {
        weatherBypass = weatherBypass2;
    }

    private static float partial() {
        return partialTick();
    }

    public static float flash() {
        return flash(partial());
    }

    public static float presence(float var0) {
        return Mth.lerp(var0, previousPresence, presence);
    }

    public static float flash(float var0) {
        if (!(flashPower <= 0.0F) && !Minecraft.getInstance().options.hideLightningFlash().get()) {
            float var1 = (float) (System.nanoTime() - flashStart) / 1.0E9F * 0.5F;
            if (var1 > 0.8F) {
                flashPower = 0.0F;
                return 0.0F;
            } else {
                float var2 = 0.16F * (float) Math.exp(-var1 / 0.1F);
                float var3 = var1 >= 0.16F ? (float) Math.exp(-(var1 - 0.16F) / 0.11F) : 0.0F;
                float var4 = var1 >= 0.37F ? 0.46F * (float) Math.exp(-(var1 - 0.37F) / 0.08F) : 0.0F;
                return Mth.clamp((var2 + var3 + var4) * flashPower, 0.0F, 1.0F) * presence(var0);
            }
        } else {
            return 0.0F;
        }
    }

    public static float boltSeed() {
        return boltSeed;
    }

    private static boolean chooseStrike(ClientLevel level, Camera camera, ThreadLocalRandom random) {
        Matrix4fc matrix = WorldProjection.levelProjection();
        if (matrix == null) {
            return false;
        } else {
            Matrix4f matrix2 = matrix.mul(camera.getViewRotationMatrix(new Matrix4f()), new Matrix4f());
            Matrix4f matrix3 = matrix2.invert(new Matrix4f());
            Vec3 vector = camera.position();
            Vector4f vector2 = new Vector4f();
            for (int index = 0; index < 32; index++) {
                float var9 = random.nextFloat(-0.72F, 0.72F);
                float var10 = random.nextFloat(-0.55F, 0.72F);
                if (!(var9 * var9 + var10 * var10 < 0.0784F)) {
                    matrix3.transform(vector2.set(var9, var10, 0.5F, 1.0F));
                    if (vector2.isFinite() && !(Math.abs(vector2.w) < 1.0E-6F)) {
                        vector2.div(vector2.w);
                        double var11 = Math.sqrt(vector2.x * vector2.x + vector2.y * vector2.y + vector2.z * vector2.z);
                        if (!(var11 < 1.0E-6)) {
                            double var13 = random.nextDouble(60.0, 110.0) / var11;
                            double var15 = vector2.x * var13;
                            double var17 = vector2.z * var13;
                            double var19 = Math.hypot(var15, var17);
                            if (!(var19 < 15.0)) {
                                int var21 = Mth.floor(vector.x + var15);
                                int var22 = Mth.floor(vector.z + var17);
                                int boltY2 = level.hasChunk(var21 >> 4, var22 >> 4) ? level.getHeight(Types.MOTION_BLOCKING, var21, var22) : Mth.floor(vector.y) - 3;
                                double var24 = Mth.clamp(vector.y + vector2.y * var13, boltY2 + 8.0, boltY2 + 50.0);
                                matrix2.transform(vector2.set((float) (var21 + 0.5 - vector.x), (float) (var24 - vector.y), (float) (var22 + 0.5 - vector.z), 1.0F));
                                if (vector2.isFinite() && !(vector2.w <= 1.0E-4F)) {
                                    var9 = vector2.x / vector2.w;
                                    var10 = vector2.y / vector2.w;
                                    if (!(Math.abs(var9) > 0.78F) && 
                                        !(Math.abs(var10) > 0.8F) && 
                                        !(var9 * var9 + var10 * var10 < 0.0784F)) {
                                        boltX = var21 + 0.5F;
                                        boltY = boltY2;
                                        boltZ = var22 + 0.5F;
                                        var15 = var21 + 0.5 - vector.x;
                                        var17 = var22 + 0.5 - vector.z;
                                        var19 = Math.hypot(var15, var17);
                                        boltNormalX = (float) (var15 / var19);
                                        boltNormalZ = (float) (var17 / var19);
                                        return true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return false;
        }
    }

    public static float boltZ() {
        return boltZ;
    }

    private static boolean rainDisabled() {
        AmbienceModule enabled = AmbienceModule.getEnabled();
        return enabled != null && enabled.stormSelected() && !enabled.rainEnabled.getValue();
    }

    public static void tick(ClientLevel level2) {
        if (level != level2) {
            level = level2;
            previousWet = 0.0F;
            wet = 0.0F;
            previousRain = 0.0F;
            rain = 0.0F;
            previousPresence = 0.0F;
            presence = 0.0F;
            boltCooldown = boltInterval;
            if (rainLoop != null) {
                rainLoop.end();
            }
            rainLoop = null;
            thunderSoundCooldown = 0;
            flashPower = 0.0F;
        }
        AmbienceModule enabled = AmbienceModule.getEnabled();
        boolean var2 = enabled != null && enabled.stormSelected() && level2.canHaveWeather();
        int boltInterval2 = enabled == null ? 140 : (int) Math.round(enabled.lightningInterval.getValue() * 20.0);
        if (boltInterval2 != boltInterval) {
            boltInterval = boltInterval2;
            boltCooldown = boltInterval2;
        }
        previousPresence = presence;
        previousRain = rain;
        previousWet = wet;
        presence = approach(presence, var2 ? 1.0F : 0.0F, var2 ? 0.033333335F : 0.02F);
        rain = approach(rain, var2 ? 0.6F : 0.0F, var2 ? 0.00625F : 0.01F);
        wet = approach(wet, var2 ? rain * 0.95F : 0.0F, var2 ? 0.008333334F : 0.00625F);
        if (rainLoop != null && rainLoop.isStopped()) {
            rainLoop = null;
        }
        if (var2 && !enabled.rainEnabled.getValue() && rainLoop != null) {
            rainLoop.end();
            rainLoop = null;
        }
        if (thunderSoundCooldown > 0) {
            thunderSoundCooldown--;
        }
        if (var2 && rain > 0.05F && enabled.stormRainDensity() > 0.0F && rainLoop == null) {
            rainLoop = new RainLoop();
            Minecraft.getInstance().getSoundManager().play(rainLoop);
        }
        if (var2 && presence > 0.9F && rain > 0.25F && --boltCooldown <= 0) {
            strike(level2);
            boltCooldown = boltInterval;
        } else if (!var2) {
            boltCooldown = boltInterval;
        }
    }

    public static float rain(float var0) {
        return rainDisabled() ? 0.0F : Mth.lerp(var0, previousRain, rain) * presence(var0);
    }

    public static float presence() {
        return presence(partial());
    }

    private static void strike(ClientLevel level) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameRenderer != null) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 vector = camera.position();
            if (chooseStrike(level, camera, random)) {
                float var5 = random.nextFloat();
                flashStart = System.nanoTime();
                flashPower = Mth.lerp(var5, 1.0F, 0.72F);
                boltSeed = random.nextFloat() * 1000.0F;
                if (thunderSoundCooldown <= 0) {
                    Vec3 vector2 = new Vec3(boltNormalX, 0.0, boltNormalZ);
                    int lastThunder2 = random.nextInt(lastThunder < 0 ? THUNDER_SOUNDS.length : THUNDER_SOUNDS.length - 1);
                    if (lastThunder >= 0 && lastThunder2 >= lastThunder) {
                        lastThunder2++;
                    }
                    lastThunder = lastThunder2;
                    float var8 = Mth.clamp(boltInterval / 100.0F, 0.55F, 1.0F);
                    SimpleSoundInstance simpleSoundInstance = new SimpleSoundInstance(
                        THUNDER_SOUNDS[lastThunder2], 
                        SoundSource.MASTER, 
                        Mth.lerp(var5, 0.5F, 0.39F) * var8, 
                        Mth.lerp(random.nextFloat(), 0.96F, 1.04F), 
                        SoundInstance.createUnseededRandom(), 
                        false, 
                        0, 
                        Attenuation.LINEAR, 
                        vector.x + vector2.x * 3.5, 
                        vector.y + 1.5, 
                        vector.z + vector2.z * 3.5, 
                        false);
                    int var10 = 3 + Math.round(var5 * 3.0F);
                    client.getSoundManager().playDelayed(simpleSoundInstance, var10);
                    thunderSoundCooldown = var10 + 83;
                }
            }
        }
    }

    public static float boltAge() {
        return flashPower > 0.0F ? (float) (System.nanoTime() - flashStart) / 1.0E9F * 0.5F : 10.0F;
    }

    public static boolean needsPass() {
        return visible() || wet > 5.0E-4F || previousWet > 5.0E-4F;
    }

    private StormWeather() {
    }

    static final class RainLoop extends AbstractTickableSoundInstance {

        private void end() {
            this.stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            AmbienceModule enabled = AmbienceModule.getEnabled();
            float var2 = enabled != null && 
                enabled.stormSelected() && 
                StormWeather.level != null && 
                StormWeather.level.canHaveWeather() ? enabled.stormRainDensity() : 0.0F;
            float var3 = enabled != null ? enabled.rainVolume.getValue().floatValue() / 100.0F : 0.0F;
            float var4 = Mth.clamp(StormWeather.rain * var2 * 0.55F, 0.0F, 0.55F) * var3;
            this.volume = StormWeather.approach(this.volume, var4, 0.015F);
            if (var4 == 0.0F && this.volume < 0.001F) {
                this.stop();
            }
        }

        private RainLoop() {
            super(StormWeather.RAIN_SOUND, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.0F;
            this.pitch = 1.0F;
        }

        @Override
        public boolean canPlaySound() {
            return !this.isStopped();
        }
    }
}
