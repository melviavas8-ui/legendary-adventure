package klodovka.klaifmvp.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.Generated;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.util.UnhookState;
import org.slf4j.LoggerFactory;

public abstract class Module {

    private final ModuleCategory category;

    private boolean visible;

    protected final BindSetting bind;

    private final Map<String, Setting<?>> settingsByName;

    private final List<Setting<?>> settings;

    protected final ModeSetting bindMode = new ModeSetting("Bind Mode", BindMode.TOGGLE.name(), BindMode.HOLD.name(), BindMode.TOGGLE.name());

    private final String name;

    private final String description;

    private Runnable stateListener;

    private boolean enabled;

    @Generated
    public ModuleCategory getCategory() {
        return this.category;
    }

    public final Setting<?> getSetting(String settingName) {
        return this.settingsByName.get(settingName);
    }

    public final void setVisible(boolean visible) {
        if (this.visible != visible) {
            this.visible = visible;
            this.onStateChanged();
        }
    }

    public final void setBindModeAt(int index, BindMode mode) {
        if (this.supportsBinds()) {
            this.bind.setMode(index, mode);
            this.onStateChanged();
        }
    }

    @Generated
    public String getDescription() {
        return this.description;
    }

    public Module(String name, String description, ModuleCategory category, int keyCode) {
        this.settings = new ArrayList<>();
        this.settingsByName = new HashMap<>();
        this.visible = true;
        this.stateListener = () -> {
        };
        this.name = name;
        this.description = description;
        this.category = category;
        this.bind = new BindSetting("Bind", keyCode);
    }

    public final void setEnabled(boolean enabled) {
        if (!enabled || UnhookState.allowsFeatureEnable()) {
            if (this.isToggleable()) {
                if (this.enabled != enabled) {
                    this.enabled = enabled;
                    if (enabled) {
                        EventBus.subscribe(this);
                        try {
                            this.onEnable();
                        } catch (Throwable failure) {
                            if (failure instanceof ModuleEnableException) {
                                LoggerFactory.getLogger(this.getClass()).warn("{} was not enabled: {}", this.name, failure.getMessage());
                            } else {
                                LoggerFactory.getLogger(this.getClass()).error("{} failed to enable", this.name, failure);
                            }
                            this.enabled = false;
                            EventBus.unsubscribe(this);
                            return;
                        }
                    } else {
                        try {
                            this.onDisable();
                        } catch (Throwable failure2) {
                            LoggerFactory.getLogger(this.getClass()).error("{} failed to disable cleanly", this.name, failure2);
                        }
                        EventBus.unsubscribe(this);
                    }
                    EventBus.call(new ModuleStateChangedEvent(this, enabled));
                    this.stateListener.run();
                }
            }
        }
    }

    @Generated
    public BindSetting getBind() {
        return this.bind;
    }

    public final BindMode getBindModeAt(int index) {
        return this.bind.getMode(index, this.getResolvedBindMode());
    }

    public final void setBindVisibleAt(int index, boolean visible) {
        if (this.supportsBinds()) {
            this.bind.setVisibleAt(index, visible);
            this.onStateChanged();
        }
    }

    public boolean isToggleable() {
        return true;
    }

    @Generated
    public ModeSetting getBindMode() {
        return this.bindMode;
    }

    @Generated
    public String getName() {
        return this.name;
    }

    public final boolean isBindVisibleAt(int index) {
        return this.supportsBinds() && this.bind.isVisibleAt(index);
    }

    public final boolean hasBindAt(int index) {
        return this.supportsBinds() && this.bind.hasIndex(index);
    }

    public final void clearBind() {
        if (this.supportsBinds()) {
            this.bind.clear();
            this.onStateChanged();
        }
    }

    @Generated
    public Runnable getStateListener() {
        return this.stateListener;
    }

    public final int addBind(int bindCode) {
        if (!this.supportsBinds()) {
            return -1;
        } else {
            int var2 = this.bind.add(bindCode);
            this.onStateChanged();
            return var2;
        }
    }

    public final BindMode getResolvedBindMode() {
        return BindMode.valueOf(this.bindMode.getValue());
    }

    public final void setBindMode(BindMode mode) {
        if (this.supportsBinds()) {
            this.bindMode.setValue(mode.name());
            this.bind.setAllModes(mode);
            this.onStateChanged();
        }
    }

    public boolean supportsBinds() {
        return true;
    }

    public final <S extends Setting<?>> S register(S setting) {
        Objects.requireNonNull(setting, "setting");
        setting.setChangeListener(this::onStateChanged);
        this.settings.add(setting);
        this.settingsByName.put(setting.getName(), setting);
        return (S) setting;
    }

    public final int setBindAt(int index, int bindCode) {
        if (!this.supportsBinds()) {
            return -1;
        } else {
            int var3 = this.bind.setAt(index, bindCode);
            this.onStateChanged();
            return var3;
        }
    }

    @Generated
    public boolean isEnabled() {
        return this.enabled;
    }

    public final void setStateListener(Runnable listener) {
        this.stateListener = listener == null ? () -> {
        } : listener;
    }

    @Generated
    public boolean isVisible() {
        return this.visible;
    }

    public final void setBind(int bindCode) {
        if (this.supportsBinds()) {
            this.bind.setSingle(bindCode);
            this.onStateChanged();
        }
    }

    public void onStateChanged() {
        this.stateListener.run();
    }

    public final void removeBindAt(int index) {
        if (this.supportsBinds()) {
            this.bind.removeAt(index);
            this.onStateChanged();
        }
    }

    public final void toggle() {
        this.setEnabled(!this.enabled);
    }

    public final int setKeyBindAt(int index, int keyCode) {
        return this.setBindAt(index, BindSetting.key(keyCode));
    }

    public final int addMouseBind(int button) {
        return this.addBind(BindSetting.mouse(button));
    }

    public final int addKeyBind(int keyCode) {
        return this.addBind(BindSetting.key(keyCode));
    }

    public final void setMouseBind(int button) {
        if (this.supportsBinds()) {
            this.bind.setSingle(BindSetting.mouse(button));
            this.onStateChanged();
        }
    }

    public final BindMode getBindModeForCode(int bindCode) {
        return this.bind.getModeForCode(bindCode, this.getResolvedBindMode());
    }

    public void onDisable() {
    }

    public final int setMouseBindAt(int index, int button) {
        return this.setBindAt(index, BindSetting.mouse(button));
    }

    public final List<Integer> getBinds() {
        return this.supportsBinds() ? this.bind.getValue() : List.of();
    }

    public final List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(this.settings);
    }

    public void onEnable() {
    }

    public final void setKeyBind(int keyCode) {
        if (this.supportsBinds()) {
            this.bind.setSingle(BindSetting.key(keyCode));
            this.onStateChanged();
        }
    }
}
