package klodovka.klaifmvp.cosmetic;

import java.util.UUID;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

public final class CosmeticCape {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("daamky", "cosmetics/daamky/cape.png");

    public static boolean visible(UUID uUID) {
        return CosmeticSync.INSTANCE.capeVisible(uUID);
    }

    private CosmeticCape() {
    }

    public static PlayerSkin apply(PlayerSkin playerSkin) {
        Texture texture = new Texture() {

            @Override
            public Identifier id() {
                return CosmeticCape.TEXTURE;
            }

            @Override
            public Identifier texturePath() {
                return CosmeticCape.TEXTURE;
            }
        };
        return new PlayerSkin(playerSkin.body(), texture, playerSkin.elytra(), playerSkin.model(), playerSkin.secure());
    }
}
