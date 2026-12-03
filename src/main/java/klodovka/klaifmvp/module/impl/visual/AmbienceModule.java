package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.world.AmbienceBlockModels;
import klodovka.klaifmvp.render.world.StormWeather;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import org.joml.Vector2f;

public final class AmbienceModule extends Module {

    public final NumberSetting snowFlutter;

    public final BooleanSetting sakuraPetals;

    public final NumberSetting rainTilt;

    public final NumberSetting roughness;

    public final NumberSetting rainDensity;

    public final NumberSetting skySpeed;

    public final NumberSetting saturationAmount;

    public final ModeSetting snowQuality;

    public final NumberSetting winterFrostAmount;

    public final BooleanSetting reflections;

    public static final String[] SKY_MODES = new String[] { 
        "Облака", "Звёзды", "Туманность", "Северное сияние", "Чёрная дыра", "Галактика", "Дымка", "Аврора", 
        "Аврора 2", "Грозовое небо", "Перламутр", "Облачный горизонт", "Световой разлом" };

    public final ColorSetting snowColor;

    public final ModeSetting section;

    private int cachedSkyModeIndex;

    private boolean rainSlantDirty;

    public final NumberSetting lightningInterval;

    public final ModeSetting snowSection;

    public final NumberSetting rainDirection;

    public final ColorSetting fogColor;

    public final BooleanSetting changeTime;

    public final ColorSetting worldColor;

    public final BooleanSetting fog;

    public final NumberSetting time;

    public final NumberSetting winterSnowDensity;

    public final ModeSetting fogGradientMode;

    private float cachedRainSlantX;

    public final BooleanSetting changeWorldColor;

    public final NumberSetting sakuraDensity;

    public final BooleanSetting winterFrost;

    public final ModeSetting skyMode;

    public final NumberSetting snowWindDirection;

    public final NumberSetting snowSizeVariation;

    public final BooleanSetting sky;

    private float cachedRainSlantZ;

    public final ModeSetting shaderMode;

    public final ColorSetting skyColor;

    public final NumberSetting rainVolume;

    public final BooleanSetting changeSaturation;

    public final NumberSetting snowWind;

    public final ModeSetting worldColorMode;

    public final NumberSetting distance;

    public final NumberSetting fogBlur;

    public final NumberSetting snowSize;

    public final BooleanSetting winterSnow;

    private boolean skyModeIndexDirty = true;

    public final ColorSetting fogColorEnd;

    public final NumberSetting winterSnowSpeed;

    public final BooleanSetting rainEnabled;

    public final NumberSetting snowNearBlur;

    public final NumberSetting snowSoftness;

    public final NumberSetting snowGusts;

    public final NumberSetting snowRotation;

    public final BooleanSetting fogGradient;

    public final NumberSetting snowDistance;

    public final NumberSetting reflectionStrength;

    public final ButtonSetting snowApplyPreset;

    public final NumberSetting skyBrightness;

    public final ColorSetting skyColorSecondary;

    public final ModeSetting snowStyle;

    public final NumberSetting snowOpacity;

    public final ModeSetting snowPreset;

    public final BooleanSetting shaderFogBlur;

    public final ModeSetting surface;

    public int resolvedWorldColor() {
        return SyncedColor.resolve(this.worldColorMode, this.worldColor);
    }

    public AmbienceModule() {
        super("Ambience", "Sky, fog, reflections and world colors", ModuleCategory.VISUAL, -1);
        this.rainSlantDirty = true;
        this.section = this.register(new ModeSetting("Раздел", "Небо", "Небо", "Туман", "Шейдер", "Цвета").nonPersistent());
        this.changeTime = this.register(new BooleanSetting("Смена времени", true).configKey("ambience.time")
            .visibleWhen(() -> this.section.is("Небо")));
        this.time = this.register(new NumberSetting(
            "Время суток", 
            18000.0, 
            0.0, 
            23999.0, 
            100.0, 
            "").configKey("ambience.time.value")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.changeTime.getValue()));
        this.sky = this.register(new BooleanSetting("Шейдерное небо", true).configKey("ambience.sky")
            .visibleWhen(() -> this.section.is("Небо") && 
            !this.stormSelected()));
        this.skyMode = this.register(new ModeSetting("Вид неба", SKY_MODES[0], SKY_MODES).configKey("ambience.sky.mode")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.sky.getValue() && 
            !this.stormSelected()));
        this.skyColor = this.register(new ColorSetting("Цвет неба", -9344072).configKey("ambience.sky.color")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.sky.getValue() && 
            !this.stormSelected()));
        this.skyColorSecondary = this.register(new ColorSetting("Второй цвет неба", -25653).configKey("ambience.sky.color.secondary")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.importedSkySelected() && 
            !this.skyMode.is("Дымка")));
        this.skySpeed = this.register(new NumberSetting(
            "Скорость неба", 
            1.0, 
            0.1, 
            3.0, 
            0.1, 
            "x").configKey("ambience.sky.speed")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.importedSkySelected()));
        this.skyBrightness = this.register(new NumberSetting(
            "Яркость неба", 
            1.0, 
            0.2, 
            2.0, 
            0.1, 
            "x").configKey("ambience.sky.brightness")
            .visibleWhen(() -> this.section.is("Небо") && 
            this.importedSkySelected()));
        this.fog = this.register(new BooleanSetting("Туман", true).configKey("ambience.fog").visibleWhen(() -> this.section.is("Туман")));
        this.distance = this.register(new NumberSetting(
            "Дальность тумана", 
            90.0, 
            16.0, 
            240.0, 
            2.0, 
            " blocks").configKey("ambience.fog.distance")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue()));
        this.fogColor = this.register(new ColorSetting("Цвет тумана", -7169355).configKey("ambience.fog.color")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue()));
        this.fogGradient = this.register(new BooleanSetting("Градиент тумана", false).configKey("ambience.fog.gradient")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue()));
        this.fogColorEnd = this.register(new ColorSetting("Второй цвет тумана", -2709793).configKey("ambience.fog.colorEnd")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue() && 
            this.fogGradient.getValue()));
        this.fogGradientMode = this.register(new ModeSetting("Направление градиента", "По высоте", "По высоте", "По дальности").configKey("ambience.fog.gradientMode")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue() && 
            this.fogGradient.getValue()));
        this.shaderFogBlur = this.register(new BooleanSetting("Фог-блюр", true).configKey("ambience.fog.blur.enabled")
            .visibleWhen(() -> this.section.is("Шейдер") || 
            this.section.is("Туман")));
        this.fogBlur = this.register(new NumberSetting(
            "Блюр тумана", 
            4.0, 
            0.0, 
            16.0, 
            0.25, 
            "").configKey("ambience.fog.blur")
            .visibleWhen(() -> this.section.is("Туман") && 
            this.fog.getValue() && 
            this.shaderFogBlur.getValue()));
        this.shaderMode = this.register(new ModeSetting(
            "Шейдер", 
            "Отражения", 
            "Ничего", 
            "Отражения", 
            "Зима", 
            "Гроза", 
            "Sakura").configKey("ambience.shader.mode")
            .visibleWhen(() -> this.section.is("Шейдер")));
        this.sakuraPetals = this.register(new BooleanSetting("Лепестки сакуры", true).configKey("ambience.sakura.petals")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.sakuraSelected()));
        this.sakuraDensity = this.register(new NumberSetting(
            "Плотность лепестков", 
            1.0, 
            0.25, 
            2.0, 
            0.25, 
            "x").configKey("ambience.sakura.density")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.sakuraSelected() && 
            this.sakuraPetals.getValue()));
        this.lightningInterval = this.register(new NumberSetting(
            "Молния каждые", 
            7.0, 
            1.0, 
            10.0, 
            1.0, 
            " сек").configKey("ambience.storm.lightningInterval")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected()));
        this.rainEnabled = this.register(new BooleanSetting("Дождь", true).configKey("ambience.storm.rain")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected()));
        this.rainDensity = this.register(new NumberSetting(
            "Плотность дождя", 
            1.0, 
            0.0, 
            2.0, 
            0.1, 
            "x").configKey("ambience.storm.rainDensity")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected() && 
            this.rainEnabled.getValue()));
        this.rainTilt = this.register(new NumberSetting(
            "Наклон дождя", 
            0.0, 
            0.0, 
            60.0, 
            1.0, 
            "°").configKey("ambience.storm.rainTilt")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected() && 
            this.rainEnabled.getValue()));
        this.rainDirection = this.register(new NumberSetting(
            "Направление дождя", 
            0.0, 
            0.0, 
            360.0, 
            5.0, 
            "°").configKey("ambience.storm.rainDirection")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected() && 
            this.rainEnabled.getValue() && 
            this.rainTilt.getValue() > 0.0));
        this.rainVolume = this.register(new NumberSetting(
            "Громкость дождя", 
            100.0, 
            1.0, 
            100.0, 
            1.0, 
            "%").configKey("ambience.storm.rainVolume")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.stormSelected() && 
            this.rainEnabled.getValue()));
        this.reflections = this.register(new BooleanSetting("Отражения на земле", true).configKey("ambience.reflections")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Отражения")));
        this.reflectionStrength = this.register(new NumberSetting(
            "Сила отражений", 
            0.75, 
            0.0, 
            1.0, 
            0.05, 
            "").configKey("ambience.reflections.strength")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Отражения") && 
            this.reflections.getValue()));
        this.surface = this.register(new ModeSetting("Покрытие", "Полированное", "Полированное", "Мокрый пол").configKey("ambience.reflections.surface")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Отражения") && 
            this.reflections.getValue()));
        this.roughness = this.register(new NumberSetting(
            "Шероховатость", 
            0.16, 
            0.0, 
            0.6, 
            0.02, 
            "").configKey("ambience.reflections.roughness")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Отражения") && 
            this.reflections.getValue()));
        this.winterSnow = this.register(new BooleanSetting("Снегопад", true).configKey("ambience.winter.snow")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Зима")));
        this.winterFrost = this.register(new BooleanSetting("Иней на блоках", true).configKey("ambience.winter.frost")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Зима")));
        this.winterFrostAmount = this.register(new NumberSetting(
            "Сила инея", 
            0.7, 
            0.1, 
            1.0, 
            0.05, 
            "").configKey("ambience.winter.frost.amount")
            .visibleWhen(() -> this.section.is("Шейдер") && 
            this.shaderMode.is("Зима") && 
            this.winterFrost.getValue()));
        this.snowPreset = this.register(new ModeSetting(
            "Пресет снега", 
            "Снегопад", 
            "Лёгкий снег", 
            "Снегопад", 
            "Метель", 
            "Кинематографичный").configKey("ambience.winter.snow.preset")
            .visibleWhen(this::snowSettingsVisible));
        this.snowApplyPreset = this.register(new ButtonSetting("Применить пресет снега", "Применить", this::applySnowPreset).visibleWhen(this::snowSettingsVisible));
        this.snowSection = this.register(new ModeSetting(
            "Настройки снега", 
            "Внешний вид", 
            "Внешний вид", 
            "Движение", 
            "Качество").nonPersistent()
            .visibleWhen(this::snowSettingsVisible));
        this.snowStyle = this.register(new ModeSetting(
            "Форма снежинок", 
            "Смешанные", 
            "Смешанные", 
            "Кристаллы", 
            "Хлопья").configKey("ambience.winter.snow.style")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.winterSnowDensity = this.register(new NumberSetting(
            "Плотность снега", 
            1.0, 
            0.2, 
            2.5, 
            0.1, 
            "").configKey("ambience.winter.snow.density")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowSize = this.register(new NumberSetting(
            "Размер снежинок", 
            1.2, 
            0.4, 
            3.0, 
            0.05, 
            "x").configKey("ambience.winter.snow.size")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowSizeVariation = this.register(new NumberSetting(
            "Разброс размера", 
            70.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.variation")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowOpacity = this.register(new NumberSetting(
            "Непрозрачность снега", 
            90.0, 
            10.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.opacity")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowSoftness = this.register(new NumberSetting(
            "Мягкость снежинок", 
            20.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.softness")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowNearBlur = this.register(new NumberSetting(
            "Размытие вблизи", 
            20.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.nearBlur")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.snowColor = this.register(new ColorSetting("Цвет снежинок", -656641).configKey("ambience.winter.snow.color")
            .visibleWhen(() -> this.snowSectionVisible("Внешний вид")));
        this.winterSnowSpeed = this.register(new NumberSetting(
            "Скорость снега", 
            1.0, 
            0.2, 
            2.5, 
            0.1, 
            "").configKey("ambience.winter.snow.speed")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowWind = this.register(new NumberSetting(
            "Сила ветра", 
            0.9, 
            0.0, 
            4.0, 
            0.1, 
            "").configKey("ambience.winter.snow.wind")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowWindDirection = this.register(new NumberSetting(
            "Направление ветра", 
            25.0, 
            0.0, 
            360.0, 
            5.0, 
            "°").configKey("ambience.winter.snow.windDirection")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowGusts = this.register(new NumberSetting(
            "Порывы ветра", 
            45.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.gusts")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowFlutter = this.register(new NumberSetting(
            "Покачивание снежинок", 
            50.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").configKey("ambience.winter.snow.flutter")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowRotation = this.register(new NumberSetting(
            "Вращение снежинок", 
            0.7, 
            0.0, 
            3.0, 
            0.1, 
            "x").configKey("ambience.winter.snow.rotation")
            .visibleWhen(() -> this.snowSectionVisible("Движение")));
        this.snowDistance = this.register(new NumberSetting(
            "Дальность снегопада", 
            28.0, 
            8.0, 
            48.0, 
            2.0, 
            "").configKey("ambience.winter.snow.distance")
            .visibleWhen(() -> this.snowSectionVisible("Качество")));
        this.snowQuality = this.register(new ModeSetting(
            "Качество снега", 
            "Сбалансированный", 
            "Экономный", 
            "Сбалансированный", 
            "Высокий").configKey("ambience.winter.snow.quality")
            .visibleWhen(() -> this.snowSectionVisible("Качество")));
        this.changeSaturation = this.register(new BooleanSetting("Насыщенность", false).configKey("render.worldtweaks.saturation")
            .visibleWhen(() -> this.section.is("Цвета")));
        this.saturationAmount = this.register(new NumberSetting(
            "Сила насыщенности", 
            0.5, 
            -1.0, 
            2.0, 
            0.05, 
            "").configKey("render.worldtweaks.saturation.amount")
            .visibleWhen(() -> this.section.is("Цвета") && 
            this.changeSaturation.getValue()));
        this.changeWorldColor = this.register(new BooleanSetting("Окраска мира", false).configKey("render.worldtweaks.changeworldcolor")
            .visibleWhen(() -> this.section.is("Цвета")));
        this.worldColorMode = this.register(SyncedColor.setting()
            .configKey("render.worldtweaks.changeworldcolor.mode")
            .visibleWhen(() -> this.section.is("Цвета") && 
            this.changeWorldColor.getValue()));
        this.worldColor = this.register(new ColorSetting("Цвет мира", -1).configKey("render.worldtweaks.changeworldcolor.color")
            .visibleWhen(() -> this.section.is("Цвета") && 
            this.changeWorldColor.getValue() && 
            SyncedColor.isCustom(this.worldColorMode)));
        Runnable runnable = () -> {
            this.skyModeIndexDirty = true;
            this.onStateChanged();
        };
        this.sky.setChangeListener(runnable);
        this.skyMode.setChangeListener(runnable);
        this.shaderMode.setChangeListener(runnable);
        Runnable runnable2 = () -> {
            this.rainSlantDirty = true;
            this.onStateChanged();
        };
        this.rainEnabled.setChangeListener(runnable2);
        this.rainTilt.setChangeListener(runnable2);
        this.rainDirection.setChangeListener(runnable2);
    }

    public boolean usesWorldColor() {
        return this.changeWorldColor.getValue();
    }

    public float effectiveFogBlur(boolean var1) {
        return this.shaderFogBlur.getValue() ? (var1 ? 2.5F : this.fogBlur.getValue().floatValue()) : 0.0F;
    }

    private boolean snowSectionVisible(String mode) {
        return this.snowSettingsVisible() && this.snowSection.is(mode);
    }

    private void applySnowPreset() {
        boolean var1 = this.snowPreset.is("Лёгкий снег");
        boolean var2 = this.snowPreset.is("Метель");
        boolean var3 = this.snowPreset.is("Кинематографичный");
        this.snowStyle.setValue(var3 ? "Кристаллы" : "Смешанные");
        this.winterSnowDensity.setValue(var1 ? 0.5 : (var2 ? 2.3 : (var3 ? 0.8 : 1.0)));
        this.winterSnowSpeed.setValue(var1 ? 0.6 : (var2 ? 1.6 : (var3 ? 0.5 : 1.0)));
        this.snowSize.setValue(var1 ? 0.95 : (var2 ? 1.0 : (var3 ? 1.7 : 1.2)));
        this.snowSizeVariation.setValue(70.0);
        this.snowOpacity.setValue(var3 ? 95.0 : 90.0);
        this.snowSoftness.setValue(var2 ? 35.0 : 20.0);
        this.snowNearBlur.setValue(var3 ? 40.0 : 20.0);
        this.snowColor.setValue(-656641);
        this.snowWind.setValue(var1 ? 0.3 : (var2 ? 2.8 : (var3 ? 0.5 : 0.9)));
        this.snowWindDirection.setValue(25.0);
        this.snowGusts.setValue(var1 ? 20.0 : (var2 ? 85.0 : 45.0));
        this.snowFlutter.setValue(var3 ? 70.0 : 50.0);
        this.snowRotation.setValue(var2 ? 1.3 : (var3 ? 0.5 : 0.7));
        this.snowDistance.setValue(var1 ? 22.0 : (var3 ? 36.0 : 28.0));
        this.snowQuality.setValue(var3 ? "Высокий" : "Сбалансированный");
    }

    private void updateRainSlant() {
        if (this.rainEnabled.getValue() && !(this.rainTilt.getValue() <= 0.0)) {
            double var1 = Math.tan(Math.toRadians(this.rainTilt.getValue()));
            double var3 = Math.toRadians(this.rainDirection.getValue());
            this.cachedRainSlantX = (float) (-Math.sin(var3) * var1);
            this.cachedRainSlantZ = (float) (Math.cos(var3) * var1);
        } else {
            this.cachedRainSlantX = this.cachedRainSlantZ = 0.0F;
        }
        this.rainSlantDirty = false;
    }

    public boolean sakuraSelected() {
        return this.shaderMode.is("Sakura");
    }

    public float stormRainDensity() {
        return this.rainEnabled.getValue() ? this.rainDensity.getValue().floatValue() : 0.0F;
    }

    public Vector2f stormRainSlant() {
        return new Vector2f(this.stormRainSlantX(), this.stormRainSlantZ());
    }

    public float stormRainSlantZ() {
        if (this.rainSlantDirty) {
            this.updateRainSlant();
        }
        return this.cachedRainSlantZ;
    }

    public float stormRainSlantX() {
        if (this.rainSlantDirty) {
            this.updateRainSlant();
        }
        return this.cachedRainSlantX;
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        AmbienceBlockModels.tick(this, event.getClient());
    }

    private boolean snowSettingsVisible() {
        return this.section.is("Шейдер") && this.shaderMode.is("Зима") && this.winterSnow.getValue();
    }

    public static AmbienceModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(AmbienceModule.class);
    }

    public int skyModeIndex() {
        if (this.skyModeIndexDirty) {
            this.cachedSkyModeIndex = this.stormSelected() ? 0 : (this.sky.getValue() ? Math.max(0, this.skyMode.indexOf(this.skyMode.getValue())) + 1 : 0);
            this.skyModeIndexDirty = false;
        }
        return this.cachedSkyModeIndex;
    }

    public boolean usesSaturation() {
        return this.changeSaturation.getValue() && Math.abs(this.saturationAmount.getValue()) > 1.0E-4;
    }

    public boolean stormSelected() {
        return this.shaderMode.is("Гроза");
    }

    public boolean importedSkySelected() {
        return this.skyModeIndex() >= 4 && !this.sakuraSelected();
    }

    public boolean usesAtmospherePass() {
        return this.sakuraSelected() || 
            this.skyModeIndex() != 0 || 
            this.fog.getValue() && 
            this.shaderFogBlur.getValue() || 
            this.shaderMode.is("Отражения") && 
            this.reflections.getValue() && 
            this.reflectionStrength.getValue() > 0.001 || 
            this.shaderMode.is("Зима") && 
            (this.winterSnow.getValue() || 
            this.winterFrost.getValue()) || 
            StormWeather.needsPass();
    }

    @Override
    public void onDisable() {
        AmbienceBlockModels.disable();
    }
}
