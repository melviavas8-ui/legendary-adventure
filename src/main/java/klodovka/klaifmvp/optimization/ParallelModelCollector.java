package klodovka.klaifmvp.optimization;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.mixin.ModelPreparationInvoker;
import klodovka.klaifmvp.mixin.RenderTypeFeatureRendererInvoker;
import klodovka.klaifmvp.optimization.ModelVertexStream.Job;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.lwjgl.system.MemoryStack;

public final class ParallelModelCollector {

    private static final List<Job> JOBS = new ArrayList<>();

    public static void clear() {
        JOBS.clear();
    }

    public static boolean buildGroup(ModelFeatureRenderer modelFeatureRenderer, List<Submit<?>> submits) {
        if (ModelVertexStream.enabled() && submits.size() >= 24) {
            JOBS.clear();
            ModelVertexStream.begin();
            try {
                for (Submit submit : submits) {
                    JOBS.add(!(submit.state() instanceof AvatarRenderState) && 
                        submit.sheetedDecalPose() == null && 
                        submit.renderType()
                        .format() == ModelVertexStream.FORMAT && 
                        (submit.uvMapping() == null || 
                        submit.uvMapping() instanceof TextureAtlasSprite) ? ModelVertexStream.add(
                        submit.model(), 
                        submit.state(), 
                        submit.pose(), 
                        submit.lightCoords(), 
                        submit.overlayCoords(), 
                        submit.tintedColor(), 
                        submit.uvMapping()) : null);
                }
            } finally {
                ModelVertexStream.end();
            }
            RenderTypeFeatureRendererInvoker renderTypeFeatureRendererInvoker = (RenderTypeFeatureRendererInvoker) modelFeatureRenderer;
            ModelPreparationInvoker modelPreparationInvoker = (ModelPreparationInvoker) modelFeatureRenderer;
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                for (int index = 0; index < submits.size(); index++) {
                    Submit submit2 = (Submit) submits.get(index);
                    Job job = JOBS.get(index);
                    if (job == null || 
                        !ModelVertexStream.emit(job, renderTypeFeatureRendererInvoker.daamky$optimization$vertexBuilder(submit2.renderType()), memoryStack)) {
                        modelPreparationInvoker.daamky$optimization$prepareModel(submit2);
                    }
                }
            } catch (Throwable failure) {
                if (memoryStack != null) {
                    try {
                        memoryStack.close();
                    } catch (Throwable failure2) {
                        failure.addSuppressed(failure2);
                    }
                }
                throw failure;
            }
            if (memoryStack != null) {
                memoryStack.close();
            }
            return true;
        } else {
            return false;
        }
    }

    private ParallelModelCollector() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
