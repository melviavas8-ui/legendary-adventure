package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ModelFeatureRenderer.class)
public interface ModelPreparationInvoker {

    @Invoker("prepareModel")
    <S> void daamky$optimization$prepareModel(Submit<S> submit);
}
