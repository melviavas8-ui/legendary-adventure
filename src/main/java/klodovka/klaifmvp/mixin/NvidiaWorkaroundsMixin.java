package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.nio.BufferOverflowException;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.compatibility.workarounds.nvidia.NvidiaWorkarounds", remap = false)
public abstract class NvidiaWorkaroundsMixin {

    @WrapMethod(method = "applyEnvironmentChanges$Windows", remap = false)
    private static void daamky$handleShortLauncherCommand(Operation<Void> operation) {
        try {
            operation.call(new Object[0]);
        } catch (BufferOverflowException failure) {
            LoggerFactory.getLogger("Daamky-NvidiaCompatibility")
                .info("Launcher command is too short for Sodium's temporary command line; using the NVIDIA OpenGL context workaround");
        }
    }
}
