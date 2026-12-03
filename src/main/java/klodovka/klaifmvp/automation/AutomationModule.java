package klodovka.klaifmvp.automation;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleEnableException;
import net.minecraft.client.Minecraft;

public abstract class AutomationModule extends Module implements AutomationOwner {

    private final AutomationPriority priority;

    private final EnumSet<AutomationResource> baseResources;

    @Override
    public final void onAutomationRevoked(RevocationReason reason) {
        Minecraft client = Minecraft.getInstance();
        Runnable runnable = () -> {
            this.onPvePreempted(reason);
            if (this.disableAfterRevocation(reason) && this.isEnabled()) {
                this.setEnabled(false);
            }
        };
        if (client.isSameThread()) {
            runnable.run();
        } else {
            client.execute(runnable);
        }
    }

    @Override
    public final void onDisable() {
        try {
            this.onPveDisable();
        } finally {
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    protected final Set<AutomationResource> baseResources() {
        return Set.copyOf(this.baseResources);
    }

    public AutomationModule(
        String name, 
        String description, 
        ModuleCategory category, 
        int keyCode, 
        AutomationPriority priority, 
        AutomationResource... resources) {
        super(name, description, category, keyCode);
        this.priority = priority;
        this.baseResources = resources.length == 0 ? EnumSet.noneOf(AutomationResource.class) : EnumSet.copyOf(Arrays.asList(resources));
    }

    protected void onPveDisable() {
    }

    protected boolean disableAfterRevocation(RevocationReason reason) {
        return true;
    }

    protected void validatePveEnable() {
    }

    private String busyOwner() {
        for (AutomationResource automationResource : this.baseResources) {
            String var3 = AutomationCoordinator.INSTANCE.ownerId(automationResource);
            if (var3 != null && !var3.equals(this.automationId())) {
                return var3;
            }
        }
        return null;
    }

    public final boolean claim(AutomationResource automationResource, AutomationResource... automationResources) {
        return AutomationCoordinator.INSTANCE.acquire(this, this.priority, automationResource, automationResources);
    }

    public final void release(AutomationResource automationResource, AutomationResource... automationResources) {
        AutomationCoordinator.INSTANCE.release(this, EnumSet.of(automationResource, automationResources));
    }

    public AutomationModule(String name, String description, int category, AutomationPriority keyCode, AutomationResource... priority) {
        this(name, description, ModuleCategory.PVE, category, keyCode, priority);
    }

    protected void onPveEnable() {
    }

    @Override
    public final void onEnable() {
        this.validatePveEnable();
        if (!AutomationCoordinator.INSTANCE.acquire(this, this.priority, this.baseResources, true)) {
            String var1 = this.busyOwner();
            throw new ModuleEnableException(var1 == null ? "automation resources are temporarily busy" : "resource is held by " + var1);
        } else {
            try {
                this.onPveEnable();
            } catch (Error | RuntimeException failure) {
                AutomationCoordinator.INSTANCE.release(this);
                throw failure;
            }
        }
    }

    public final boolean owns(AutomationResource automationResource) {
        return AutomationCoordinator.INSTANCE.owns(this, automationResource);
    }

    protected void onPvePreempted(RevocationReason reason) {
    }
}
