package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderTypes.class)
public class RenderTypesMixin {

    @Unique
    private static final Map<Identifier, RenderType> daamky$optimization$translucent = new ConcurrentHashMap<>();

    @WrapOperation(method = "entityTranslucent(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object daamky$optimization$translucent(BiFunction<Object, Object, Object> biFunction, Object var1, Object var2, Operation<Object> operation) {
        return daamky$optimization$lookup(daamky$optimization$translucent, biFunction, var1, var2, operation);
    }

    @Unique
    private static Object daamky$optimization$lookup(
        Map<Identifier, RenderType> map, 
        BiFunction<Object, Object, Object> biFunction, 
        Object var2, 
        Object var3, 
        Operation<Object> operation) {
        if ((Boolean) var3 && OptimizationOptions.lookupCaches()) {
            RenderType renderType = (RenderType) map.get(var2);
            if (renderType == null) {
                renderType = (RenderType) operation.call(new Object[] { biFunction, var2, var3 });
                map.put((Identifier) var2, renderType);
            }
            return renderType;
        } else {
            return operation.call(new Object[] { biFunction, var2, var3 });
        }
    }
}
