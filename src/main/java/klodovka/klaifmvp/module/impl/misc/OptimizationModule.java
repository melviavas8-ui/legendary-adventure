package klodovka.klaifmvp.module.impl.misc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.optimization.FrameActivation;
import klodovka.klaifmvp.render.gui.GuiScaleOverride;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.EntityTypes;

public final class OptimizationModule extends Module {

    public final BooleanSetting lazyClear;

    public final BooleanSetting preparedTextCache;

    public final NumberSetting entityAnimDistance;

    public final BooleanSetting lookupCaches;

    public final BooleanSetting itemLod;

    private OptionsSnapshot backupSnapshot;

    public final BooleanSetting spawnerTickCache;

    public final BooleanSetting spawnerReplay;

    public final BooleanSetting bidiCache;

    public final BooleanSetting blockEntityCache;

    public final BooleanSetting particleLod;

    public final BooleanSetting particlePhysics;

    public final BooleanSetting particleCap;

    public final BooleanSetting noExplosions;

    public final BooleanSetting particleLight;

    public final BooleanSetting noWaterParticles;

    public final BooleanSetting entityAnimFreeze;

    public final NumberSetting spawnerDistance;

    public final BooleanSetting entityLod;

    public final BooleanSetting microOpts;

    public final NumberSetting itemLodDistance;

    public final NumberSetting backgroundFpsLimit;

    public final BooleanSetting parallelParticles;

    public final BooleanSetting backgroundFps;

    public final NumberSetting particleCapAmount;

    public final BooleanSetting frameFence;

    public final BooleanSetting spawnerCull;

    public final BooleanSetting guiAnimatedItems;

    private static OptimizationModule instance;

    private boolean settingsApplied;

    public final BooleanSetting noPotionParticles;

    public final BooleanSetting playerLod;

    public final BooleanSetting writerCache;

    public final BooleanSetting noWeather;

    public final BooleanSetting noBlockBreakParticles;

    public final NumberSetting entityLodDistance;

    public final BooleanSetting noCampfireSmoke;

    public final BooleanSetting hudCache;

    public final BooleanSetting itemSingleCopy;

    public final BooleanSetting optimizedSettings = this.register(new BooleanSetting("Устанавливать оптимизированные настройки", false));

    public final BooleanSetting cullInvisibleEntities;

    public final BooleanSetting signCache;

    public final BooleanSetting skinAtlas;

    public final BooleanSetting parallelModels;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public final BooleanSetting fboShare;

    private void onOptimizedSettingsChanged() {
        if (this.isEnabled()) {
            if (this.optimizedSettings.getValue()) {
                this.applyOptimizedSettings();
            } else {
                this.restoreOriginalSettings();
            }
        }
    }

    public static OptimizationModule getInstance() {
        return instance;
    }

    private Path getBackupPath() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gameDirectory != null) {
            Path path = client.gameDirectory.toPath().resolve("daamky");
            try {
                Files.createDirectories(path);
            } catch (Exception failure) {
            }
            return path.resolve("options_backup.json");
        } else {
            return Path.of("options_backup.json");
        }
    }

    public static boolean shouldCullInvisibleEntity(EntityRenderState entityRenderState) {
        return isFeatureActive() && 
            instance.cullInvisibleEntities.getValue() ? entityRenderState != null && 
            entityRenderState.entityType != EntityTypes.PLAYER && 
            !(entityRenderState instanceof LivingEntityRenderState) && 
            entityRenderState.isInvisible && 
            entityRenderState.nameTag == null : false;
    }

    public static boolean isFeatureActive() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onDisable() {
        FrameActivation.clear();
        if (this.settingsApplied) {
            this.restoreOriginalSettings();
        }
    }

    private void restoreOriginalSettings() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.options != null) {
            Options options = client.options;
            if (this.backupSnapshot == null) {
                Path backupPath = this.getBackupPath();
                if (Files.exists(backupPath)) {
                    try (BufferedReader bufferedReader = Files.newBufferedReader(backupPath)) {
                        this.backupSnapshot = (OptionsSnapshot) GSON.fromJson(bufferedReader, OptionsSnapshot.class);
                    } catch (Exception failure) {
                    }
                }
            }
            if (this.backupSnapshot != null) {
                try {
                    this.backupSnapshot.applyTo(options);
                    options.save();
                } catch (Exception failure2) {
                }
                this.backupSnapshot = null;
            }
            try {
                Files.deleteIfExists(this.getBackupPath());
            } catch (Exception failure3) {
            }
            this.settingsApplied = false;
        }
    }

    public static boolean shouldRemoveParticle(ParticleOptions particleOptions) {
        if (isFeatureActive() && particleOptions != null) {
            ParticleType type = particleOptions.getType();
            if (!instance.noExplosions.getValue() || type != ParticleTypes.EXPLOSION && type != ParticleTypes.EXPLOSION_EMITTER) {
                if (!instance.noCampfireSmoke.getValue() || 
                    type != ParticleTypes.CAMPFIRE_COSY_SMOKE && 
                    type != ParticleTypes.CAMPFIRE_SIGNAL_SMOKE) {
                    if (instance.noPotionParticles.getValue() && type == ParticleTypes.ENTITY_EFFECT) {
                        return true;
                    } else {
                        return !instance.noBlockBreakParticles.getValue() || 
                            type != ParticleTypes.BLOCK && 
                            type != ParticleTypes.BLOCK_MARKER ? instance.noWaterParticles.getValue() && 
                            (type == ParticleTypes.SPLASH || 
                            type == ParticleTypes.BUBBLE || 
                            type == ParticleTypes.BUBBLE_POP || 
                            type == ParticleTypes.BUBBLE_COLUMN_UP || 
                            type == ParticleTypes.RAIN || 
                            type == ParticleTypes.UNDERWATER) : true;
                    }
                } else {
                    return true;
                }
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    @Override
    public void onEnable() {
        FrameActivation.activated();
        if (this.optimizedSettings.getValue()) {
            this.applyOptimizedSettings();
        }
    }

    public static boolean shouldRemoveWeather() {
        return isFeatureActive() && instance.noWeather.getValue();
    }

    public OptimizationModule() {
        super("Optimization", "Кэширование рендера, многопоточная подготовка и оптимизация эффектов", ModuleCategory.MISC, -1);
        this.noExplosions = this.register(new BooleanSetting("Удалять взрывы", true));
        this.noCampfireSmoke = this.register(new BooleanSetting("Удалять дым костров", true));
        this.noPotionParticles = this.register(new BooleanSetting("Удалять частицы зелий", true));
        this.noBlockBreakParticles = this.register(new BooleanSetting("Удалять частицы блоков", true));
        this.noWaterParticles = this.register(new BooleanSetting("Удалять частицы воды", true));
        this.cullInvisibleEntities = this.register(new BooleanSetting("Не рендерить невидимых", true));
        this.noWeather = this.register(new BooleanSetting("Удалять погоду", false));
        this.guiAnimatedItems = this.register(new BooleanSetting("Анимация GUI по монитору", true).configKey("optimization.guiAnimatedItems"));
        this.frameFence = this.register(new BooleanSetting("Один fence на кадр", true).configKey("optimization.frameFence"));
        this.lazyClear = this.register(new BooleanSetting("Холст без отвязки", true).configKey("optimization.lazyClear"));
        this.itemSingleCopy = this.register(new BooleanSetting("Одна копия выброшенного стака", false).configKey("optimization.itemSingleCopy"));
        this.bidiCache = this.register(new BooleanSetting("Кэш раскладки текста", true).configKey("optimization.bidiCache"));
        this.preparedTextCache = this.register(new BooleanSetting("Кэш готового текста", true).configKey("optimization.preparedTextCache"));
        this.itemLod = this.register(new BooleanSetting("LOD предметов", false).configKey("optimization.itemLod"));
        this.entityLod = this.register(new BooleanSetting("LOD сущностей", true).configKey("optimization.entityLod"));
        this.playerLod = this.register(new BooleanSetting("LOD игроков", false).configKey("optimization.playerLod")
            .visibleWhen(() -> false));
        this.entityAnimFreeze = this.register(new BooleanSetting("Анимация дальних раз в тик", false).configKey("optimization.entityAnimFreeze"));
        this.particleLight = this.register(new BooleanSetting("Кэш освещения частиц", true).configKey("optimization.particleLight"));
        this.particlePhysics = this.register(new BooleanSetting("Простая физика частиц", true).configKey("optimization.particlePhysics"));
        this.particleLod = this.register(new BooleanSetting("LOD частиц", true).configKey("optimization.particleLod"));
        this.parallelParticles = this.register(new BooleanSetting("Многопоточные частицы", true).configKey("optimization.parallelParticles"));
        this.parallelModels = this.register(new BooleanSetting("Многопоточные модели", true).configKey("optimization.parallelModels"));
        this.spawnerCull = this.register(new BooleanSetting("Скрыть мобов спавнеров", true).configKey("optimization.spawnerCull"));
        this.spawnerTickCache = this.register(new BooleanSetting("Кэш ближних спавнеров", true).configKey("optimization.spawnerTickCache"));
        this.spawnerReplay = this.register(new BooleanSetting("Спавнеры по тикам", true).configKey("optimization.spawnerReplay"));
        this.lookupCaches = this.register(new BooleanSetting("Кэш поисков", true).configKey("optimization.lookupCaches"));
        this.microOpts = this.register(new BooleanSetting("Мелкие ускорения", true).configKey("optimization.microOpts"));
        this.hudCache = this.register(new BooleanSetting("HUD с частотой монитора", true).configKey("optimization.hudCache"));
        this.skinAtlas = this.register(new BooleanSetting("Атлас скинов", false).configKey("optimization.skinAtlas")
            .visibleWhen(() -> false));
        this.writerCache = this.register(new BooleanSetting("Кэш буфера Sodium", true).configKey("optimization.writerCache"));
        this.signCache = this.register(new BooleanSetting("Кэш табличек", true).configKey("optimization.signCache"));
        this.fboShare = this.register(new BooleanSetting("Общие FBO", true).configKey("optimization.fboShare"));
        this.blockEntityCache = this.register(new BooleanSetting("Кэш блок-сущностей", true).configKey("optimization.blockEntityCache"));
        this.backgroundFps = this.register(new BooleanSetting("Лимит FPS в фоне", true).configKey("optimization.backgroundFps"));
        this.backgroundFpsLimit = this.register(new NumberSetting(
            "FPS в фоне", 
            30.0, 
            5.0, 
            120.0, 
            5.0, 
            "").configKey("optimization.backgroundFpsLimit")
            .visibleWhen(this.backgroundFps::getValue));
        this.particleCap = this.register(new BooleanSetting("Лимит частиц", true).configKey("optimization.particleCap"));
        this.particleCapAmount = this.register(new NumberSetting(
            "Макс. частиц на группу", 
            4000.0, 
            500.0, 
            16000.0, 
            500.0, 
            "").configKey("optimization.particleCapAmount")
            .visibleWhen(this.particleCap::getValue));
        this.itemLodDistance = this.register(new NumberSetting(
            "Дистанция LOD предметов", 
            8.0, 
            4.0, 
            48.0, 
            1.0, 
            " м").configKey("optimization.itemLodDistance")
            .visibleWhen(this.itemLod::getValue));
        this.entityLodDistance = this.register(new NumberSetting(
            "Дистанция LOD сущностей", 
            35.0, 
            8.0, 
            96.0, 
            1.0, 
            " м").configKey("optimization.entityLodDistance")
            .visibleWhen(this.entityLod::getValue));
        this.entityAnimDistance = this.register(new NumberSetting(
            "Дистанция анимации раз в тик", 
            16.0, 
            4.0, 
            96.0, 
            1.0, 
            " м").configKey("optimization.entityAnimDistance")
            .visibleWhen(this.entityAnimFreeze::getValue));
        this.spawnerDistance = this.register(new NumberSetting(
            "Дистанция спавнеров", 
            16.0, 
            4.0, 
            96.0, 
            1.0, 
            " м").configKey("optimization.spawnerDistance")
            .visibleWhen(this.spawnerCull::getValue));
        instance = this;
        this.optimizedSettings.setChangeListener(this::onOptimizedSettingsChanged);
    }

    private void applyOptimizedSettings() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.options != null) {
            Options options = client.options;
            if (this.backupSnapshot == null) {
                Path backupPath = this.getBackupPath();
                if (Files.exists(backupPath)) {
                    try (BufferedReader bufferedReader = Files.newBufferedReader(backupPath)) {
                        this.backupSnapshot = (OptionsSnapshot) GSON.fromJson(bufferedReader, OptionsSnapshot.class);
                    } catch (Exception failure) {
                    }
                }
                if (this.backupSnapshot == null) {
                    this.backupSnapshot = new OptionsSnapshot(options);
                    try (BufferedWriter bufferedWriter = Files.newBufferedWriter(backupPath)) {
                        GSON.toJson(this.backupSnapshot, bufferedWriter);
                    } catch (Exception failure2) {
                    }
                }
            }
            try {
                if (!GuiScaleOverride.active() && options.framerateLimit().get() != 260) {
                    options.framerateLimit().set(260);
                }
                if (options.cloudStatus().get() != CloudStatus.OFF) {
                    options.cloudStatus().set(CloudStatus.OFF);
                }
                if (options.ambientOcclusion().get()) {
                    options.ambientOcclusion().set(false);
                }
                if (options.particles().get() != ParticleStatus.MINIMAL) {
                    options.particles().set(ParticleStatus.MINIMAL);
                }
                if (options.entityShadows().get()) {
                    options.entityShadows().set(false);
                }
                if (options.enableVsync().get()) {
                    options.enableVsync().set(false);
                }
                if (options.cutoutLeaves().get()) {
                    options.cutoutLeaves().set(false);
                }
                if (options.vignette().get()) {
                    options.vignette().set(false);
                }
                if (options.improvedTransparency().get()) {
                    options.improvedTransparency().set(false);
                }
                if (options.biomeBlendRadius().get() != 0) {
                    options.biomeBlendRadius().set(0);
                }
                if (options.renderDistance().get() > 8) {
                    options.renderDistance().set(8);
                }
                if (options.simulationDistance().get() > 6) {
                    options.simulationDistance().set(6);
                }
                if (options.screenEffectScale().get() != 0.0) {
                    options.screenEffectScale().set(0.0);
                }
                if (options.fovEffectScale().get() != 0.0) {
                    options.fovEffectScale().set(0.0);
                }
                if (options.darknessEffectScale().get() != 0.0) {
                    options.darknessEffectScale().set(0.0);
                }
                if (options.weatherRadius().get() != 0) {
                    options.weatherRadius().set(0);
                }
                if (options.cloudRange().get() != 0) {
                    options.cloudRange().set(0);
                }
                options.save();
                this.settingsApplied = true;
            } catch (Exception failure3) {
            }
        }
    }

    public static final class OptionsSnapshot {

        public int mipmapLevels;

        public double fovEffectScale;

        public static final boolean fho = false;

        public int biomeBlendRadius;

        public boolean vignette;

        public String cloudStatus;

        public double darknessEffectScale;

        public double entityDistanceScaling;

        public int cloudRange;

        public boolean cutoutLeaves;

        public double screenEffectScale;

        public boolean bobView;

        public int framerateLimit;

        public int simulationDistance;

        public int weatherRadius;

        public boolean ambientOcclusion;

        public boolean enableVsync;

        public String particles;

        public boolean improvedTransparency;

        public int renderDistance;

        public boolean entityShadows;

        public OptionsSnapshot() {
        }

        public OptionsSnapshot(Options options) {
            this.framerateLimit = options.framerateLimit().get();
            this.cloudStatus = options.cloudStatus().get().name();
            this.ambientOcclusion = options.ambientOcclusion().get();
            this.particles = options.particles().get().name();
            this.renderDistance = options.renderDistance().get();
            this.simulationDistance = options.simulationDistance().get();
            this.entityShadows = options.entityShadows().get();
            this.enableVsync = options.enableVsync().get();
            this.bobView = options.bobView().get();
            this.biomeBlendRadius = options.biomeBlendRadius().get();
            this.mipmapLevels = options.mipmapLevels().get();
            this.cutoutLeaves = options.cutoutLeaves().get();
            this.vignette = options.vignette().get();
            this.improvedTransparency = options.improvedTransparency().get();
            this.screenEffectScale = options.screenEffectScale().get();
            this.fovEffectScale = options.fovEffectScale().get();
            this.darknessEffectScale = options.darknessEffectScale().get();
            this.entityDistanceScaling = options.entityDistanceScaling().get();
            this.weatherRadius = options.weatherRadius().get();
            this.cloudRange = options.cloudRange().get();
        }

        public void applyTo(Options options) {
            if (!GuiScaleOverride.active() && options.framerateLimit().get() != this.framerateLimit) {
                options.framerateLimit().set(this.framerateLimit);
            }
            if (this.cloudStatus != null) {
                try {
                    CloudStatus cloudStatus = CloudStatus.valueOf(this.cloudStatus);
                    if (options.cloudStatus().get() != cloudStatus) {
                        options.cloudStatus().set(cloudStatus);
                    }
                } catch (Exception failure) {
                }
            }
            if (options.ambientOcclusion().get() != this.ambientOcclusion) {
                options.ambientOcclusion().set(this.ambientOcclusion);
            }
            if (this.particles != null) {
                try {
                    ParticleStatus particleStatus = ParticleStatus.valueOf(this.particles);
                    if (options.particles().get() != particleStatus) {
                        options.particles().set(particleStatus);
                    }
                } catch (Exception failure2) {
                }
            }
            if (options.renderDistance().get() != this.renderDistance) {
                options.renderDistance().set(this.renderDistance);
            }
            if (options.simulationDistance().get() != this.simulationDistance) {
                options.simulationDistance().set(this.simulationDistance);
            }
            if (options.entityShadows().get() != this.entityShadows) {
                options.entityShadows().set(this.entityShadows);
            }
            if (options.enableVsync().get() != this.enableVsync) {
                options.enableVsync().set(this.enableVsync);
            }
            if (options.bobView().get() != this.bobView) {
                options.bobView().set(this.bobView);
            }
            if (options.biomeBlendRadius().get() != this.biomeBlendRadius) {
                options.biomeBlendRadius().set(this.biomeBlendRadius);
            }
            if (options.mipmapLevels().get() != this.mipmapLevels) {
                options.mipmapLevels().set(this.mipmapLevels);
            }
            if (options.cutoutLeaves().get() != this.cutoutLeaves) {
                options.cutoutLeaves().set(this.cutoutLeaves);
            }
            if (options.vignette().get() != this.vignette) {
                options.vignette().set(this.vignette);
            }
            if (options.improvedTransparency().get() != this.improvedTransparency) {
                options.improvedTransparency().set(this.improvedTransparency);
            }
            if (options.screenEffectScale().get() != this.screenEffectScale) {
                options.screenEffectScale().set(this.screenEffectScale);
            }
            if (options.fovEffectScale().get() != this.fovEffectScale) {
                options.fovEffectScale().set(this.fovEffectScale);
            }
            if (options.darknessEffectScale().get() != this.darknessEffectScale) {
                options.darknessEffectScale().set(this.darknessEffectScale);
            }
            if (options.entityDistanceScaling().get() != this.entityDistanceScaling) {
                options.entityDistanceScaling().set(this.entityDistanceScaling);
            }
            if (options.weatherRadius().get() != this.weatherRadius) {
                options.weatherRadius().set(this.weatherRadius);
            }
            if (options.cloudRange().get() != this.cloudRange) {
                options.cloudRange().set(this.cloudRange);
            }
        }
    }
}
