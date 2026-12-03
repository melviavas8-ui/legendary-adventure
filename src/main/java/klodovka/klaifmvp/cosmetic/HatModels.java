package klodovka.klaifmvp.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Draw;
import org.joml.Matrix4f;

public final class HatModels {

    public static final HatModels INSTANCE = new HatModels();

    private final Map<HatStyle, List<Draw>> designs = new EnumMap<>(HatStyle.class);

    private HatModels() {
        for (HatStyle hatStyle : HatStyle.values()) {
            this.designs.put(hatStyle, List.of(new Draw(new Matrix4f().translate(0.0F, -0.505F, 0.0F)
                .scale(0.0625F, -0.0625F, 0.0625F), AnimalHatGeometry.create(hatStyle))));
        }
    }

    static void fitToHead(PoseStack pose, float var1, boolean var2) {
        float var3 = var2 ? Math.max(var1, 1.03F) : var1;
        pose.translate(0.0F, -0.5F - (var2 ? 0.0625F : 0.0F), 0.0F);
        pose.scale(var3, var3, var3);
        pose.translate(0.0F, 0.5F, 0.0F);
    }

    public List<Draw> frame(HatStyle hatStyle, float var2) {
        if (hatStyle == HatStyle.CROWN) {
            float var3 = 0.08F * (float) Math.sin(var2 * 1.4F);
            Matrix4f matrix = new Matrix4f().translate(0.0F, -0.505F - (0.7F + var3) / 16.0F, 0.0F)
                .rotateY((float) (var2 % 32.0F * Math.PI * 2.0 / 32.0))
                .scale(0.0625F, -0.0625F, 0.0625F);
            return List.of(new Draw(matrix, this.designs.get(hatStyle).getFirst().quads()));
        } else {
            return this.designs.get(hatStyle);
        }
    }
}
