package klodovka.klaifmvp.mixin;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySynchronization.PackedRegistryEntry;
import net.minecraft.resources.ResourceKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.multiplayer.RegistryDataCollector$ContentsCollector")
public abstract class ContentsCollectorMixin {

    @Unique
    private static final Logger daamky$LOGGER = LoggerFactory.getLogger("DaamkyRegistrySync");

    @Shadow
    @Final
    private Map<ResourceKey<? extends Registry<?>>, List<PackedRegistryEntry>> elements;

    @Unique
    private final Set<ResourceKey<? extends Registry<?>>> daamky$reportedReplays = new HashSet<>();

    @Inject(method = "append", at = @At("HEAD"), cancellable = true)
    private void daamky$ignoreReplayedContents(ResourceKey<? extends Registry<?>> resourceKey, List<PackedRegistryEntry> packedRegistryEntries, CallbackInfo callback) {
        var packedRegistryEntries2 = this.elements.get(resourceKey);
        if (packedRegistryEntries2 != null && 
            !packedRegistryEntries.isEmpty() && 
            packedRegistryEntries.size() <= packedRegistryEntries2.size()) {
            int var5 = packedRegistryEntries2.size() - packedRegistryEntries.size();
            for (int index = 0; index <= var5; index++) {
                if (((PackedRegistryEntry) packedRegistryEntries2.get(index)).id()
                    .equals(((PackedRegistryEntry) packedRegistryEntries.getFirst()).id()) && 
                    packedRegistryEntries2.subList(index, index + packedRegistryEntries.size())
                    .equals(packedRegistryEntries)) {
                    callback.cancel();
                    if (this.daamky$reportedReplays.add(resourceKey)) {
                        daamky$LOGGER.warn("Ignored repeated registry contents for {} ({} unchanged entries)", resourceKey.identifier(), packedRegistryEntries.size());
                    }
                    return;
                }
            }
        }
    }
}
