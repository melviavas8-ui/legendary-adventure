package klodovka.klaifmvp.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Draw;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class CosmeticSubmit {

    public static void submit(PoseStack pose, SubmitNodeCollector submitNodeCollector, int var2, Identifier identifier, List<Draw> draws) {
        submit(pose, submitNodeCollector, var2, identifier, draws, 0);
    }

    private CosmeticSubmit() {
    }

    public static void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var2, 
        Identifier identifier, 
        List<Draw> draws, 
        int var5) {
        ClientLevel level = Minecraft.getInstance().level;
        int var7 = level == null ? 0 : level.getSkyDarken();
        submitNodeCollector.submitCustomGeometry(pose, CosmeticRenderTypes.material(identifier), (pose2, vertexConsumer) -> {
            Vector3f vector = new Vector3f();
            Vector3f vector2 = new Vector3f();
            Vector3f vector3 = new Vector3f();
            Vector3f vector4 = new Vector3f();
            Vector3f vector5 = new Vector3f();
            for (Draw draw : draws) {
                for (Quad quad : draw.quads()) {
                    vector.set((Vector3fc) quad.points().get(0)).mulPosition(draw.transform());
                    vector2.set((Vector3fc) quad.points().get(1)).mulPosition(draw.transform());
                    vector3.set((Vector3fc) quad.points().get(2)).mulPosition(draw.transform());
                    vector4.set(vector2).sub(vector).cross(vector3.sub(vector)).normalize();
                    int var15 = quad.luminous() && var5 != 0 ? var5 | 0xFF000000 : CosmeticShading.shade(quad.color(), var2, var7);
                    for (int index = 0; index < 4; index++) {
                        vector5.set((Vector3fc) quad.points().get(index)).mulPosition(draw.transform());
                        vertexConsumer.addVertex(pose2, vector5.x, vector5.y, vector5.z)
                            .setColor(var15)
                            .setUv(quad.uv()[index * 2], quad.uv()[index * 2 + 1])
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(quad.luminous() ? 15728880 : var2)
                            .setNormal(pose2, vector4.x, vector4.y, vector4.z);
                    }
                }
            }
        });
    }
}
