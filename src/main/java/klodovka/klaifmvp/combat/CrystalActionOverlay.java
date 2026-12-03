package klodovka.klaifmvp.combat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.render.world.CrystalAuraEspRenderer;
import klodovka.klaifmvp.render.world.CrystalAuraEspRenderer.Box;
import klodovka.klaifmvp.render.world.WorldRenderContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalActionOverlay {

    private final List<Flash> flashes = new ArrayList<>();

    private final List<Box> boxes = new ArrayList<>();

    private BlockPos digPos;

    private float digProgress;

    private long digTime;

    private void draw(BlockPos pos, Type type, float var3, float var4) {
        int color = Math.clamp((long) Math.round(var4 * 255.0F), 0, 255) << 24 | type.rgb;
        if (color >>> 24 > 0) {
            this.boxes.add(new Box(box(pos, var3), color));
        }
    }

    public void digging(BlockPos pos, float var2, long digTime) {
        this.digPos = pos.immutable();
        this.digProgress = Math.clamp(var2, 0.0F, 1.0F);
        this.digTime = digTime;
    }

    // $VF: Removed empty exception range
    public void render(
        CrystalAuraEspRenderer crystalAuraEspRenderer, 
        RenderTarget renderTarget, 
        WorldRenderContext worldRenderContext, 
        BlockPos pos, 
        Type type, 
        long var6) {
        this.flashes.removeIf(flash -> var6 - flash.time() >= 300L);
        if (this.digPos != null && var6 - this.digTime >= 300L) {
            this.digPos = null;
        }
        this.boxes.clear();
        try {
            if (pos != null && type != null) {
                this.draw(pos, type, 0.85F, 0.2F);
            }
            for (Flash flash2 : this.flashes) {
                float var10 = Math.clamp((float) (var6 - flash2.time()) / 300.0F, 0.0F, 1.0F);
                this.draw(flash2.pos(), flash2.type(), 0.4F + 0.6F * var10, (1.0F - var10) * 0.39215687F);
            }
            if (this.digPos != null) {
                float var14 = 1.0F - Math.clamp((float) (var6 - this.digTime - 140L) / 160.0F, 0.0F, 1.0F);
                this.draw(this.digPos, Type.DIG, 0.55F + 0.45F * this.digProgress, (0.2F + 0.25F * this.digProgress) * var14);
            }
            crystalAuraEspRenderer.render(renderTarget, worldRenderContext.cameraRenderState(), this.boxes);
        } finally {
            this.boxes.clear();
        }
    }

    static AABB box(BlockPos pos, float var1) {
        Vec3 vector = Vec3.atCenterOf(pos);
        double var3 = 0.5 * Math.clamp(var1, 0.05F, 1.0F);
        return new AABB(vector.subtract(var3, var3, var3), vector.add(var3, var3, var3));
    }

    public void confirmed(BlockPos pos, Type type, long time) {
        this.flashes.removeIf(flash -> flash.pos().equals(pos) && flash.type() == type);
        if (this.flashes.size() >= 64) {
            this.flashes.removeFirst();
        }
        this.flashes.add(new Flash(pos.immutable(), type, time));
    }

    public void clear() {
        this.flashes.clear();
        this.boxes.clear();
        this.digPos = null;
        this.digProgress = 0.0F;
        this.digTime = 0L;
    }

    record Flash(BlockPos pos, Type type, long time) {
    }

    public static enum Type {

        OBSIDIAN(2981375), CRYSTAL(11814655), ANCHOR(16755261), DIG(16725815);

        // $VF: synthetic field
        final int rgb;

        private Type(int rgb) {
            this.rgb = rgb;
        }
    }
}
