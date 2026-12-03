package klodovka.klaifmvp.cosmetic;

import klodovka.klaifmvp.cosmetic.ImportedCosmetics.Item;
import org.joml.Matrix4f;

final class CosmeticBodyTransform {

    private CosmeticBodyTransform() {
    }

    static Matrix4f body(Item item) {
        float var1 = item.scale();
        return new Matrix4f().translate(-var1 * (item.x() + 0.5F), -var1 * (item.y() + 0.51F), var1 * (item.z() + 0.5F))
            .scale(var1 / 16.0F, -var1 / 16.0F, var1 / 16.0F);
    }

    static Matrix4f limb(Item item) {
        float var1 = item.scale();
        return new Matrix4f().translate(var1 * item.x(), var1 * item.y(), var1 * item.z()).scale(-var1 / 16.0F, var1 / 16.0F, var1 / 16.0F);
    }
}
