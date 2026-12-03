package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Draw;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WingModels {

    private final Map<WingStyle, Map<String, List<Quad>>> designs;

    public static final WingModels INSTANCE = new WingModels();

    private final AnimatedCosmeticModel model = new AnimatedCosmeticModel("wings/dragon", false);

    public List<Draw> frame(WingStyle wingStyle, float var2, float var3, float var4) {
        return this.model.frame(var2, var3, var4, this.designs.getOrDefault(wingStyle, Map.of()));
    }

    public List<Draw> attachedFrame(WingStyle wingStyle, float var2, float var3, float var4, float var5) {
        var draws = this.frame(wingStyle, var2, var3, var4);
        ArrayList list = new ArrayList(draws.size() + 2);
        ArrayList list2 = new ArrayList(2);
        for (int index = 0; index < 2; index++) {
            float var10 = index == 0 ? 1.0F : -1.0F;
            int var11 = index * 2;
            Vector3f vector = new Vector3f(var10 * 2.86603F, 20.29358F, 3.2519F).mulPosition(((Draw) draws.get(var11)).transform());
            Matrix4f matrix = new Matrix4f().translate(var10 * 1.6F / 16.0F, 0.23125F, 0.265625F)
                .scale(var5)
                .translate(-vector.x, -vector.y, -vector.z);
            for (int index2 = var11; index2 < var11 + 2; index2++) {
                Draw draw = (Draw) draws.get(index2);
                list.add(new Draw(new Matrix4f(matrix).mul(draw.transform()), draw.quads()));
            }
            list2.add(CosmeticDraw.draw(wingStyle, var10, ((Draw) list.get(var11)).transform()));
        }
        list.addAll(list2);
        return List.copyOf(list);
    }

    private WingModels() {
        this.designs = new EnumMap<>(WingStyle.class);
        for (WingStyle wingStyle : WingStyle.values()) {
            this.designs.put(wingStyle, switch(wingStyle) {
                case SERAPH, BUTTERFLY, MECHA, REVENANT ->
                    WingGeometry.create(wingStyle);
                default ->
                    WingStructure.create(wingStyle);
            });
        }
    }
}
