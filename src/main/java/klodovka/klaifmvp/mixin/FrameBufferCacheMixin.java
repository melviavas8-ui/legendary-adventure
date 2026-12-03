package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache.CacheKey;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import klodovka.klaifmvp.optimization.FastDepthClear;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FrameBufferCache.class)
public class FrameBufferCacheMixin {

    @Shadow
    @Final
    private Object2IntMap<CacheKey> cache;

    @Inject(method = "getFbo", at = @At("RETURN"))
    private void daamky$optimization$rememberDepth(DirectStateAccess directStateAccess, List<FrameBufferAttachment> frameBufferAttachments, FrameBufferAttachment frameBufferAttachment, CallbackInfoReturnable<Integer> callback) {
        if (frameBufferAttachment != null && frameBufferAttachment.fboMipLevel() == 0) {
            FastDepthClear.remember(frameBufferAttachment.glId(), callback.getReturnValueI());
        }
    }

    @Inject(method = "deklaifmvpFbo", at = @At("HEAD"))
    private void daamky$optimization$forget(CacheKey cacheKey, CallbackInfo callback) {
        if (this.cache.containsKey(cacheKey)) {
            FastDepthClear.forget(this.cache.getInt(cacheKey));
        }
    }
}
