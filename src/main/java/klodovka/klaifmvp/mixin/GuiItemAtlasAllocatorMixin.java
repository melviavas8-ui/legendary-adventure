package klodovka.klaifmvp.mixin;

import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import net.minecraft.client.gui.render.GuiItemAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiItemAtlas.class)
public interface GuiItemAtlasAllocatorMixin {

    @Accessor("allocator")
    DynamicAtlasAllocator<Object> daamky$optimization$allocator();
}
