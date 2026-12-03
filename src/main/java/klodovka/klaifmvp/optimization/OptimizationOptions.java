package klodovka.klaifmvp.optimization;

import klodovka.klaifmvp.module.impl.misc.OptimizationModule;

public final class OptimizationOptions {

    public static boolean entityLod() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().entityLod.getValue();
    }

    public static boolean lazyClear() {
        return GlStateShortcuts.allowsStateShortcuts() && 
            OptimizationModule.isFeatureActive() && 
            OptimizationModule.getInstance().lazyClear.getValue();
    }

    public static boolean parallelModels() {
        return OptimizationModule.isFeatureActive() && 
            OptimizationModule.getInstance().parallelModels.getValue() && 
            Runtime.getRuntime()
            .availableProcessors() >= 4 && 
            !IrisState.active();
    }

    public static boolean signCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().signCache.getValue();
    }

    public static boolean frameFence() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().frameFence.getValue();
    }

    public static boolean preparedTextCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().preparedTextCache.getValue();
    }

    public static boolean hudCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().hudCache.getValue();
    }

    public static boolean playerLod() {
        return false;
    }

    private OptimizationOptions() {
    }

    public static boolean entityAnimFreeze() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().entityAnimFreeze.getValue();
    }

    public static boolean itemBounds() {
        return lookupCaches();
    }

    public static boolean lookupCaches() {
        return false;
    }

    public static boolean particleLight() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().particleLight.getValue();
    }

    public static boolean microOpts() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().microOpts.getValue();
    }

    public static boolean spawnerCull() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().spawnerCull.getValue();
    }

    public static int itemLodDistance() {
        return OptimizationModule.getInstance() == null ? 8 : OptimizationModule.getInstance().itemLodDistance.getValue().intValue();
    }

    public static boolean microOpts3() {
        return microOpts();
    }

    public static boolean itemSingleCopy() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().itemSingleCopy.getValue();
    }

    public static boolean fboShare() {
        return GlStateShortcuts.allowsStateShortcuts() && 
            OptimizationModule.isFeatureActive() && 
            OptimizationModule.getInstance().fboShare.getValue();
    }

    public static int backgroundFpsLimit() {
        OptimizationModule optimizationModule = OptimizationModule.getInstance();
        return OptimizationModule.isFeatureActive() && 
            optimizationModule.backgroundFps.getValue() ? optimizationModule.backgroundFpsLimit.getValue()
            .intValue() : 0;
    }

    public static boolean spawnerTickCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().spawnerTickCache.getValue();
    }

    public static boolean particlePhysics() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().particlePhysics.getValue();
    }

    public static boolean writerCache() {
        return false;
    }

    public static boolean itemLod() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().itemLod.getValue();
    }

    public static boolean skinAtlas() {
        return false;
    }

    public static int entityAnimDistance() {
        return OptimizationModule.getInstance() == null ? 16 : OptimizationModule.getInstance().entityAnimDistance.getValue().intValue();
    }

    public static boolean microOpts2() {
        return microOpts();
    }

    public static boolean guiAnimatedItems() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().guiAnimatedItems.getValue();
    }

    public static boolean blockEntityCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().blockEntityCache.getValue();
    }

    public static boolean tboCache() {
        return GlStateShortcuts.allowsStateShortcuts() && microOpts();
    }

    public static boolean particleLod() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().particleLod.getValue();
    }

    public static boolean bidiCache() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().bidiCache.getValue();
    }

    public static int entityLodDistance() {
        return OptimizationModule.getInstance() == null ? 35 : OptimizationModule.getInstance().entityLodDistance.getValue().intValue();
    }

    public static int particleCap() {
        OptimizationModule optimizationModule = OptimizationModule.getInstance();
        return OptimizationModule.isFeatureActive() && 
            optimizationModule.particleCap.getValue() ? optimizationModule.particleCapAmount.getValue()
            .intValue() : 0;
    }

    public static boolean spawnerReplay() {
        return OptimizationModule.isFeatureActive() && OptimizationModule.getInstance().spawnerReplay.getValue();
    }

    public static boolean parallelParticles() {
        return OptimizationModule.isFeatureActive() && 
            OptimizationModule.getInstance().parallelParticles.getValue() && 
            Runtime.getRuntime()
            .availableProcessors() >= 4;
    }

    public static int spawnerDistance() {
        return OptimizationModule.getInstance() == null ? 16 : OptimizationModule.getInstance().spawnerDistance.getValue().intValue();
    }
}
