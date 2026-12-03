package klodovka.klaifmvp.automation.navigation;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import org.slf4j.LoggerFactory;

public final class NavigationService implements Navigator {

    private Navigator delegate;

    public static final NavigationService INSTANCE = new NavigationService();

    // $VF: Removed empty exception range
    private synchronized Navigator optional() {
        if (this.delegate != null) {
            return this.delegate;
        } else {
            try {
                Class.forName("baritone.api.BaritoneAPI", false, this.getClass().getClassLoader());
                Constructor declaredConstructor = Class.forName("klodovka.klaifmvp.pve.navigation.BaritoneNavigatorBackend")
                    .getDeclaredConstructor();
                declaredConstructor.setAccessible(true);
                this.delegate = (Navigator) declaredConstructor.newInstance();
                return this.delegate;
            } catch (LinkageError | RuntimeException | ReflectiveOperationException failure) {
                return null;
            }
        }
    }

    @Override
    public void setMineBounds(BlockPos pos, BlockPos pos2) {
        this.required().setMineBounds(pos, pos2);
    }

    @Override
    public List<BlockPos> miningTargets() {
        Navigator navigator = this.optional();
        return navigator == null ? List.of() : navigator.miningTargets();
    }

    @Override
    public String diagnostics() {
        Navigator navigator = this.optional();
        return navigator == null ? "Baritone unavailable" : navigator.diagnostics();
    }

    @Override
    public boolean isMining() {
        Navigator navigator = this.optional();
        return navigator != null && navigator.isMining();
    }

    private Navigator required() {
        Navigator navigator = this.optional();
        if (navigator != null && navigator.isAvailable()) {
            return navigator;
        } else {
            throw new IllegalStateException("Baritone недоступен");
        }
    }

    @Override
    public void setMineRenderColor(int var1) {
        this.required().setMineRenderColor(var1);
    }

    @Override
    public void pathToAny(List<BlockPos> posList) {
        this.required().pathToAny(posList);
    }

    @Override
    public Optional<Double> estimatedTicksToGoal() {
        Navigator navigator = this.optional();
        return navigator == null ? Optional.empty() : navigator.estimatedTicksToGoal();
    }

    @Override
    public void end() {
        if (this.delegate != null) {
            this.delegate.end();
        }
    }

    @Override
    public boolean isPathing() {
        Navigator navigator = this.optional();
        return navigator != null && navigator.isPathing();
    }

    @Override
    public void mine(int var1, Block... blocks) {
        this.required().mine(var1, blocks);
    }

    @Override
    public void cancel() {
        if (this.delegate != null) {
            this.delegate.cancel();
        }
    }

    @Override
    public void setMineAoeLevel(int var1) {
        this.required().setMineAoeLevel(var1);
    }

    @Override
    public Optional<BlockPos> currentGoal() {
        Navigator navigator = this.optional();
        return navigator == null ? Optional.empty() : navigator.currentGoal();
    }

    @Override
    public void begin(NavigationPolicy navigationPolicy) {
        this.required().begin(navigationPolicy);
    }

    @Override
    public boolean isAvailable() {
        Navigator navigator = this.optional();
        return navigator != null && navigator.isAvailable();
    }

    @Override
    public void beginParkour() {
        this.required().beginParkour();
    }

    @Override
    public void pathTo(BlockPos pos, int var2) {
        this.required().pathTo(pos, var2);
    }

    public synchronized void shutdown() {
        if (this.delegate != null) {
            try {
                this.delegate.getClass().getDeclaredMethod("shutdown").invoke(this.delegate);
            } catch (LinkageError | RuntimeException | ReflectiveOperationException failure) {
                LoggerFactory.getLogger(this.getClass()).warn("Unable to stop optional Baritone workers", failure);
            }
        }
    }

    private NavigationService() {
    }
}
