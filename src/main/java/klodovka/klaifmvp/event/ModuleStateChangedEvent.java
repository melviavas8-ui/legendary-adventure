package klodovka.klaifmvp.event;

import lombok.Generated;
import klodovka.klaifmvp.module.Module;

public final class ModuleStateChangedEvent extends Event {

    private final boolean enabled;

    private final Module feature;

    @Generated
    public boolean isEnabled() {
        return this.enabled;
    }

    public boolean isDisabled() {
        return !this.enabled;
    }

    public ModuleStateChangedEvent(Module module, boolean enabled) {
        this.feature = module;
        this.enabled = enabled;
    }

    @Generated
    public Module getFeature() {
        return this.feature;
    }
}
