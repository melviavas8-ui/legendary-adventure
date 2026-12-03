package klodovka.klaifmvp.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.RenderPipelines;

public final class RenderPipelineRegistry {

    private static final Method REGISTER;

    private static final Set<RenderPipeline> owned = Collections.newSetFromMap(new IdentityHashMap<>());

    private RenderPipelineRegistry() {
    }

    static {
        try {
            REGISTER = RenderPipelines.class.getDeclaredMethod("register", RenderPipeline.class);
            REGISTER.setAccessible(true);
        } catch (ReflectiveOperationException var1) {
            throw new ExceptionInInitializerError(var1);
        }
    }

    public static void release() {
        try {
            Field declaredField = RenderPipelines.class.getDeclaredField("PIPELINES_BY_LOCATION");
            declaredField.setAccessible(true);
            ((Map) declaredField.get(null)).values().removeIf(owned::contains);
            owned.clear();
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot unregister runtime pipelines", failure);
        }
    }

    // $VF: Removed empty exception range
    public static Snippet snippet(String var0) {
        try {
            Field declaredField = RenderPipelines.class.getDeclaredField(var0);
            declaredField.setAccessible(true);
            return (Snippet) declaredField.get(null);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot read pipeline snippet " + var0, failure);
        }
    }

    // $VF: Removed empty exception range
    public static RenderPipeline register(RenderPipeline renderPipeline) {
        try {
            owned.add(renderPipeline);
            return (RenderPipeline) REGISTER.invoke(null, renderPipeline);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot register LUMI pipeline", failure);
        }
    }
}
