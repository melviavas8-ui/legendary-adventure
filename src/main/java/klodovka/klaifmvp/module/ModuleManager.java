package klodovka.klaifmvp.module;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.config.ModuleConfigStore;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.module.impl.combat.AnchorAuraModule;
import klodovka.klaifmvp.module.impl.combat.AntiBotModule;
import klodovka.klaifmvp.module.impl.combat.AntiThornsModule;
import klodovka.klaifmvp.module.impl.combat.AntiTotemExploitModule;
import klodovka.klaifmvp.module.impl.combat.ArrowSwapModule;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.AutoClickerModule;
import klodovka.klaifmvp.module.impl.combat.AutoExplosionModule;
import klodovka.klaifmvp.module.impl.combat.AutoGappleModule;
import klodovka.klaifmvp.module.impl.combat.AutoPotionModule;
import klodovka.klaifmvp.module.impl.combat.AutoSwapModule;
import klodovka.klaifmvp.module.impl.combat.AutoTotemModule;
import klodovka.klaifmvp.module.impl.combat.BowAimbotModule;
import klodovka.klaifmvp.module.impl.combat.BowSpammerModule;
import klodovka.klaifmvp.module.impl.combat.CriticalsModule;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import klodovka.klaifmvp.module.impl.combat.CrystalBlockerModule;
import klodovka.klaifmvp.module.impl.combat.CrystalOptimizerModule;
import klodovka.klaifmvp.module.impl.combat.ElytraResolverModule;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.module.impl.combat.HeadSwapModule;
import klodovka.klaifmvp.module.impl.combat.HitBoxesModule;
import klodovka.klaifmvp.module.impl.combat.MaceHelperModule;
import klodovka.klaifmvp.module.impl.combat.NoEntityTraceModule;
import klodovka.klaifmvp.module.impl.combat.NoFriendDamageModule;
import klodovka.klaifmvp.module.impl.combat.ShieldBlockerModule;
import klodovka.klaifmvp.module.impl.combat.SnowTrapModule;
import klodovka.klaifmvp.module.impl.combat.TargetPearlModule;
import klodovka.klaifmvp.module.impl.combat.TriggerBotModule;
import klodovka.klaifmvp.module.impl.combat.VelocityModule;
import klodovka.klaifmvp.module.impl.combat.WebTrapModule;
import klodovka.klaifmvp.module.impl.misc.AnyDeskModule;
import klodovka.klaifmvp.module.impl.misc.AuctionHelperModule;
import klodovka.klaifmvp.module.impl.misc.AutoBuyModule;
import klodovka.klaifmvp.module.impl.misc.AutoDuelModule;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.module.impl.misc.AutoTpaAcceptModule;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule;
import klodovka.klaifmvp.module.impl.misc.BpFarmModule;
import klodovka.klaifmvp.module.impl.misc.ChestStealerModule;
import klodovka.klaifmvp.module.impl.misc.ChickenGunModule;
import klodovka.klaifmvp.module.impl.misc.ClickGUIModule;
import klodovka.klaifmvp.module.impl.misc.DeathCoordsModule;
import klodovka.klaifmvp.module.impl.misc.ElytraHelperModule;
import klodovka.klaifmvp.module.impl.misc.FastBreakModule;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.misc.InvseeExploitModule;
import klodovka.klaifmvp.module.impl.misc.ItemScrollerModule;
import klodovka.klaifmvp.module.impl.misc.KillMessageModule;
import klodovka.klaifmvp.module.impl.misc.NameProtectModule;
import klodovka.klaifmvp.module.impl.misc.NoFallModule;
import klodovka.klaifmvp.module.impl.misc.OptimizationModule;
import klodovka.klaifmvp.module.impl.misc.ScoreboardHealthModule;
import klodovka.klaifmvp.module.impl.misc.ServerHelperModule;
import klodovka.klaifmvp.module.impl.misc.StaffCheckerRWModule;
import klodovka.klaifmvp.module.impl.misc.StreamerModeModule;
import klodovka.klaifmvp.module.impl.misc.ToggleSoundsModule;
import klodovka.klaifmvp.module.impl.misc.UnhookClientModule;
import klodovka.klaifmvp.module.impl.misc.UseTrackerModule;
import klodovka.klaifmvp.module.impl.movement.AirStuckModule;
import klodovka.klaifmvp.module.impl.movement.AutoJumpModule;
import klodovka.klaifmvp.module.impl.movement.DragonFlyModule;
import klodovka.klaifmvp.module.impl.movement.ElytraMotionModule;
import klodovka.klaifmvp.module.impl.movement.GrimGlideModule;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.module.impl.movement.JesusModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.movement.NoSlowModule;
import klodovka.klaifmvp.module.impl.movement.NoWebModule;
import klodovka.klaifmvp.module.impl.movement.ParkourModule;
import klodovka.klaifmvp.module.impl.movement.ScaffoldModule;
import klodovka.klaifmvp.module.impl.movement.SpearExploitModule;
import klodovka.klaifmvp.module.impl.movement.SpeedModule;
import klodovka.klaifmvp.module.impl.movement.SpiderModule;
import klodovka.klaifmvp.module.impl.movement.SprintModule;
import klodovka.klaifmvp.module.impl.movement.StrafeModule;
import klodovka.klaifmvp.module.impl.movement.SuperFireworkModule;
import klodovka.klaifmvp.module.impl.movement.TimerModule;
import klodovka.klaifmvp.module.impl.movement.TpBackModule;
import klodovka.klaifmvp.module.impl.movement.WallClimbModule;
import klodovka.klaifmvp.module.impl.movement.WaterBoostModule;
import klodovka.klaifmvp.module.impl.movement.WaterSpeedModule;
import klodovka.klaifmvp.module.impl.player.AimingItemsModule;
import klodovka.klaifmvp.module.impl.player.AntiAFKModule;
import klodovka.klaifmvp.module.impl.player.AutoFishModule;
import klodovka.klaifmvp.module.impl.player.AutoLeaveModule;
import klodovka.klaifmvp.module.impl.player.AutoRespawnModule;
import klodovka.klaifmvp.module.impl.player.AutoToolModule;
import klodovka.klaifmvp.module.impl.player.ClickPearlModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.module.impl.player.FullBrightModule;
import klodovka.klaifmvp.module.impl.player.GriefJoinerModule;
import klodovka.klaifmvp.module.impl.player.KeyFinderModule;
import klodovka.klaifmvp.module.impl.player.NoDelayModule;
import klodovka.klaifmvp.module.impl.player.NoPushModule;
import klodovka.klaifmvp.module.impl.player.TeleportAncientDebrisModule;
import klodovka.klaifmvp.module.impl.pve.AppleFarmerModule;
import klodovka.klaifmvp.module.impl.pve.AutoArmorModule;
import klodovka.klaifmvp.module.impl.pve.AutoAuthModule;
import klodovka.klaifmvp.module.impl.pve.AutoBrewModule;
import klodovka.klaifmvp.module.impl.pve.AutoMineModule;
import klodovka.klaifmvp.module.impl.pve.AutoUseModule;
import klodovka.klaifmvp.module.impl.pve.AutoWardenModule;
import klodovka.klaifmvp.module.impl.pve.ClanInvestModule;
import klodovka.klaifmvp.module.impl.pve.ClanUpgradeModule;
import klodovka.klaifmvp.module.impl.pve.MineHelperModule;
import klodovka.klaifmvp.module.impl.pve.NukerModule;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.module.impl.visual.ArrowsModule;
import klodovka.klaifmvp.module.impl.visual.AspectRatioModule;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.module.impl.visual.BetterTabModule;
import klodovka.klaifmvp.module.impl.visual.BlockESPModule;
import klodovka.klaifmvp.module.impl.visual.BlockOutlineModule;
import klodovka.klaifmvp.module.impl.visual.BoxModule;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.module.impl.visual.CosmeticsModule;
import klodovka.klaifmvp.module.impl.visual.CrosshairModule;
import klodovka.klaifmvp.module.impl.visual.CrystalChamsModule;
import klodovka.klaifmvp.module.impl.visual.FireworkESPModule;
import klodovka.klaifmvp.module.impl.visual.FreeLookModule;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.module.impl.visual.HitEffectModule;
import klodovka.klaifmvp.module.impl.visual.ItemPhysicsModule;
import klodovka.klaifmvp.module.impl.visual.JumpCirclesModule;
import klodovka.klaifmvp.module.impl.visual.KillApplauseModule;
import klodovka.klaifmvp.module.impl.visual.LyricsWorldModule;
import klodovka.klaifmvp.module.impl.visual.M9BayonetModule;
import klodovka.klaifmvp.module.impl.visual.MotionBlurModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.module.impl.visual.ParticlesModule;
import klodovka.klaifmvp.module.impl.visual.PopChamsModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.module.impl.visual.SkeletonESPModule;
import klodovka.klaifmvp.module.impl.visual.SmoothCameraModule;
import klodovka.klaifmvp.module.impl.visual.SpheresModule;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import klodovka.klaifmvp.module.impl.visual.TestModule;
import klodovka.klaifmvp.module.impl.visual.TrajectoriesModule;
import klodovka.klaifmvp.module.impl.visual.ViewModelModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;

public final class ModuleManager {

    private boolean initialized;

    private static final long TOGGLE_PRESS_DEBOUNCE_NANOS = 75000000L;

    private final Map<Module, Set<Integer>> activeHoldBinds;

    private ScheduledFuture<?> pendingSave;

    private final ScheduledExecutorService configWriter;

    private final ModuleConfigStore configStore;

    private final Map<String, Module> features = new LinkedHashMap<>();

    private boolean silentToggle;

    private final Map<Module, Map<Integer, Long>> lastTogglePressNanos;

    private volatile boolean shuttingDown;

    private static final Set<Class<? extends Module>> MENU_HIDDEN_TYPES = Set.of(
        ClanInvestModule.class, 
        MineHelperModule.class, 
        NukerModule.class, 
        AutoAuthModule.class, 
        AppleFarmerModule.class, 
        AutoWardenModule.class, 
        AutoMineModule.class, 
        TeleportAncientDebrisModule.class, 
        ScaffoldModule.class, 
        TpBackModule.class, 
        TimerModule.class, 
        ParkourModule.class, 
        GlobalsModule.class);

    public static final ModuleManager INSTANCE = new ModuleManager();

    private final Object saveLock;

    private final Map<Class<? extends Module>, Module> featuresByType = new ConcurrentHashMap<>();

    public void initialize() {
        if (this.initialized) {
            return;
        }
        HUDModule hud = new HUDModule();
        List.<Module>of(
            new SprintModule(), 
            new DragonFlyModule(), 
            new SpearExploitModule(), 
            new JesusModule(), 
            new SpiderModule(), 
            new NoFallModule(), 
            new SpeedModule(), 
            new StrafeModule(), 
            new AutoJumpModule(), 
            new GuiMoveModule(), 
            new NoClipModule(), 
            new NoPushModule(), 
            new NoWebModule(), 
            new AimingItemsModule(), 
            new NoSlowModule(), 
            new WallClimbModule(), 
            new WaterBoostModule(), 
            new WaterSpeedModule(), 
            new AirStuckModule(), 
            new SuperFireworkModule(), 
            new ElytraMotionModule(), 
            new GrimGlideModule(), 
            new AntiBotModule(), 
            new AntiThornsModule(), 
            new AntiTotemExploitModule(), 
            new AuraModule(), 
            new CriticalsModule(), 
            new MaceHelperModule(), 
            new CrystalAuraModule(), 
            new AnchorAuraModule(), 
            new WebTrapModule(), 
            new ShieldBlockerModule(), 
            new CrystalBlockerModule(), 
            new SnowTrapModule(), 
            new TriggerBotModule(), 
            new AutoTotemModule(), 
            new AutoClickerModule(), 
            new HitBoxesModule(), 
            new VelocityModule(), 
            new BowAimbotModule(), 
            new BowSpammerModule(), 
            new NoFriendDamageModule(), 
            new NoEntityTraceModule(), 
            new AutoSwapModule(), 
            new ArrowSwapModule(), 
            new HeadSwapModule(), 
            new AutoPotionModule(), 
            new AutoExplosionModule(), 
            new CrystalOptimizerModule(), 
            new ElytraTargetModule(), 
            new ElytraResolverModule(), 
            new TargetPearlModule(), 
            new AutoDuelModule(), 
            new AutoGappleModule(), 
            hud, 
            new ClickGUIModule(), 
            new ChickenGunModule(), 
            new UnhookClientModule(), 
            new ArrowsModule(), 
            new NameTagsModule(), 
            new BoxModule(), 
            new TargetESPModule(), 
            new ParticlesModule(), 
            new HitEffectModule(), 
            new TestModule(), 
            new JumpCirclesModule(), 
            new TrajectoriesModule(), 
            new SkeletonESPModule(), 
            new FireworkESPModule(), 
            new PopChamsModule(), 
            new KillApplauseModule(), 
            new ChamsModule(), 
            new CrystalChamsModule(), 
            new OptimizationModule(), 
            new RemovalsModule(), 
            new FreeCamModule(), 
            new FreeLookModule(), 
            new SmoothCameraModule(), 
            new AspectRatioModule(), 
            new SpheresModule(), 
            new CrosshairModule(), 
            new SwingAnimationModule(), 
            new ViewModelModule(), 
            new ShaderHandsModule(), 
            new M9BayonetModule(), 
            new LyricsWorldModule(), 
            new BlockOutlineModule(), 
            new BlockESPModule(), 
            new BetterTabModule(), 
            new BetterMinecraftModule(), 
            new ItemPhysicsModule(), 
            new AmbienceModule(), 
            new CosmeticsModule(), 
            new MotionBlurModule(), 
            new NameProtectModule(), 
            new StreamerModeModule(), 
            new AnyDeskModule(), 
            new InvseeExploitModule(), 
            new ScoreboardHealthModule(), 
            new DeathCoordsModule(), 
            new KillMessageModule(), 
            new AuctionHelperModule(), 
            new AutoBuyModule(), 
            new AutoSellModule(), 
            new ServerHelperModule(), 
            new AutoTpaAcceptModule(), 
            new ChestStealerModule(), 
            new ElytraHelperModule(), 
            new ItemScrollerModule(), 
            new ToggleSoundsModule(), 
            new BassSoundModule(), 
            new UseTrackerModule(), 
            new StaffCheckerRWModule(), 
            new BpFarmModule(), 
            new AutoRespawnModule(), 
            new FullBrightModule(), 
            new AutoToolModule(), 
            new KeyFinderModule(), 
            new ClickPearlModule(), 
            new AutoLeaveModule(), 
            new AutoFishModule(), 
            new AutoBrewModule(), 
            new AntiAFKModule(), 
            new NoDelayModule(), 
            new FastBreakModule(), 
            new GriefJoinerModule(), 
            new AutoArmorModule(), 
            new AutoUseModule(), 
            new ClanUpgradeModule())
            .forEach(this::register);
        this.configStore.load(this);
        this.shuttingDown = false;
        this.initialized = true;
    }

    public static boolean isShownInMenu(Module module) {
        return module != null && !MENU_HIDDEN_TYPES.contains(module.getClass());
    }

    @Subscribe
    public void onShutdown(ShutdownEvent event) {
        this.shuttingDown = true;
        synchronized (this.saveLock) {
            if (this.pendingSave != null) {
                this.pendingSave.cancel(false);
                this.pendingSave = null;
            }
        }
        this.initialized = false;
        this.configWriter.shutdownNow();
        try {
            this.configWriter.awaitTermination(2L, TimeUnit.SECONDS);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
        }
        try {
            this.configStore.save(this.configStore.snapshot(this));
        } catch (Throwable failure2) {
            System.err.println("Daamky final config save failed: " + failure2);
        }
    }

    @Subscribe
    public void onFeatureToggle(ModuleStateChangedEvent event) {
        if (!UnhookState.isTransitioning() && !(event.getFeature() instanceof UnhookClientModule)) {
            if (this.initialized && !this.silentToggle) {
                NotificationsHud.module(event.getFeature(), event.isEnabled());
                ToggleSoundsModule.playToggle(event.getFeature(), event.isEnabled());
            }
        }
    }

    public JsonObject snapshotConfiguration() {
        return this.configStore.snapshot(this);
    }

    private String normalize(String var1) {
        return var1.toLowerCase(Locale.ROOT);
    }

    private void dispatchBind(int bindCode, int var2) {
        if (!UnhookState.isActive()) {
            Minecraft client = Minecraft.getInstance();
            if (client.gui.screen() == null && !ClickGuiManager.isOpen()) {
                if (var2 == 1 || var2 == 0) {
                    for (Module module : this.features.values()) {
                        if (module.supportsBinds() && module.isToggleable() && module.getBind().matchesCode(bindCode)) {
                            this.handleBindInput(module, bindCode, var2);
                        }
                    }
                }
            }
        }
    }

    public boolean saveConfigAs(String var1) {
        return this.initialized && this.configStore.saveNamed(var1, this.configStore.snapshot(this));
    }

    public void restoreConfiguration(JsonObject json) {
        if (json != null) {
            JsonObject asJsonObject = json.getAsJsonObject("features");
            if (asJsonObject != null) {
                for (Module module : this.features.values()) {
                    JsonObject asJsonObject2 = asJsonObject.getAsJsonObject(module.getName());
                    if (asJsonObject2 != null) {
                        ModuleConfigStore.loadFeatureConfiguration(module, asJsonObject2);
                    }
                }
                for (Module module2 : this.features.values()) {
                    JsonObject asJsonObject3 = asJsonObject.getAsJsonObject(module2.getName());
                    if (asJsonObject3 != null) {
                        ModuleConfigStore.loadFeatureEnabledState(module2, asJsonObject3);
                    }
                }
            }
        }
    }

    @Subscribe(priority = 500)
    public void onKeyboardInput(KeyboardInputEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null && !ClickGuiManager.isOpen()) {
            this.dispatchBind(BindSetting.key(event.getKey()), event.getAction());
        }
    }

    public void save() {
        if (!UnhookState.isTransitioning()) {
            if (this.initialized && !this.shuttingDown) {
                JsonObject json = this.configStore.snapshot(this);
                synchronized (this.saveLock) {
                    if (this.pendingSave != null) {
                        this.pendingSave.cancel(false);
                    }
                    try {
                        this.pendingSave = this.configWriter.schedule(() -> {
                            try {
                                if (!this.shuttingDown) {
                                    this.configStore.save(json);
                                }
                            } catch (Throwable failure) {
                                System.err.println("Daamky config save failed: " + failure);
                            }
                        }, 2L, TimeUnit.SECONDS);
                    } catch (RejectedExecutionException failure2) {
                        this.pendingSave = null;
                    }
                }
            }
        }
    }

    @Subscribe(priority = 500)
    public void onMouseInput(MouseButtonInputEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null && !ClickGuiManager.isOpen()) {
            this.dispatchBind(BindSetting.mouse(event.getButton()), event.getAction());
        }
    }

    public Module getFeature(String var1) {
        return this.features.get(this.normalize(var1));
    }

    public <T extends Module> T getFeature(Class<T> type) {
        return (T) type.cast(this.featuresByType.get(type));
    }

    private void handleBindInput(Module module, int bindCode, int var3) {
        if (module.getBindModeForCode(bindCode) == BindMode.HOLD) {
            var set = this.activeHoldBinds.computeIfAbsent(module, module2 -> new LinkedHashSet<>());
            if (var3 == 1) {
                if (set.add(bindCode)) {
                    module.setEnabled(true);
                }
            } else {
                set.remove(bindCode);
                if (set.isEmpty()) {
                    this.activeHoldBinds.remove(module);
                    module.setEnabled(false);
                }
            }
        } else {
            if (var3 == 1) {
                long var4 = System.nanoTime();
                var map = this.lastTogglePressNanos.computeIfAbsent(module, module3 -> new HashMap<>());
                Long var7 = map.put(bindCode, var4);
                if (var7 != null && var4 - var7 < 75000000L) {
                    return;
                }
                module.toggle();
            }
        }
    }

    public List<String> configNames() {
        return this.configStore.listNamed();
    }

    public boolean deleteConfig(String var1) {
        return this.configStore.deleteNamed(var1);
    }

    private ModuleManager() {
        this.configStore = new ModuleConfigStore();
        this.configWriter = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "Daamky Config Writer");
            thread.setDaemon(true);
            return thread;
        });
        this.saveLock = new Object();
        this.activeHoldBinds = new IdentityHashMap<>();
        this.lastTogglePressNanos = new IdentityHashMap<>();
    }

    public void register(Module module) {
        String var2 = this.normalize(module.getName());
        if (this.features.containsKey(var2)) {
            throw new IllegalArgumentException("Duplicate feature name: " + module.getName());
        } else {
            module.setStateListener(this::save);
            this.features.put(var2, module);
            this.featuresByType.put((Class<? extends Module>) module.getClass(), module);
        }
    }

    public Collection<Module> getFeatures() {
        return Collections.unmodifiableCollection(this.features.values());
    }

    public List<Module> getFeatures(ModuleCategory moduleCategory) {
        ArrayList<Module> modules = new ArrayList();
        for (Module module : this.features.values()) {
            if (module.getCategory() == moduleCategory) {
                modules.add(module);
            }
        }
        return modules;
    }

    public void releaseHeldBinds() {
        List<Module> modules = List.copyOf(this.activeHoldBinds.keySet());
        this.activeHoldBinds.clear();
        for (Module module : modules) {
            module.setEnabled(false);
        }
    }

    public <T extends Module> T getEnabled(Class<T> type) {
        if (!UnhookState.allowsFeatureEnable()) {
            return null;
        } else {
            Module feature = this.getFeature(type);
            return (T) (feature != null && feature.isEnabled() ? feature : null);
        }
    }

    public void resetToDefaults() {
        this.silentToggle = true;
        try {
            this.releaseHeldBinds();
            for (Module module : this.features.values()) {
                if (module.isToggleable() && module.isEnabled()) {
                    module.setEnabled(false);
                }
            }
            for (Module module2 : this.features.values()) {
                module2.setVisible(true);
                if (module2.supportsBinds()) {
                    module2.clearBind();
                    module2.setBindMode(BindMode.TOGGLE);
                    for (int index = 0; index < module2.getBind().size(); index++) {
                        module2.setBindVisibleAt(index, true);
                    }
                }
                module2.getSettings().forEach(setting -> setting.reset());
            }
            MenuConfig.resetPreserving("accounts", "selectedAccount", "selectedAccountType");
            Language.resetToDefault();
            AccentColors.resetToDefault();
            HUDModule feature = this.getFeature(HUDModule.class);
            if (feature != null) {
                feature.resetLayout();
                feature.setEnabled(false);
            }
            this.save();
        } finally {
            this.silentToggle = false;
        }
    }

    // $VF: Removed empty exception range
    public boolean loadConfig(String var1) {
        if (!this.initialized) {
            return false;
        } else {
            this.silentToggle = true;
            boolean var2;
            try {
                if (this.configStore.loadNamed(this, var1)) {
                    this.save();
                    return true;
                }
                var2 = false;
            } finally {
                this.silentToggle = false;
            }
            return var2;
        }
    }
}
