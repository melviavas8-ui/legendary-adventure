package klodovka.klaifmvp.automation.mining;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.server.ServerProfile;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public enum BulldozerLevel {

    STANDARD(0, 1), BULLDOZER_I(1, 9), BULLDOZER_II(2, 27);

    private static final Pattern BULLDOZER = Pattern.compile("(?iuU)\\bбульдозер\\s*(?:[:\\-]?\\s*)?(ii|i|2|1)\\b");

    private final int bulldozerLevel;

    // $VF: synthetic field
    private final int maximumBlocksPerBreak;

    public static BulldozerLevel detect(ServerProfile serverProfile, ItemStack stack) {
        if (serverProfile == ServerProfile.FUNTIME && stack != null && !stack.isEmpty()) {
            BulldozerLevel bulldozerLevel = STANDARD;
            for (Entry entry : stack.getEnchantments().entrySet()) {
                String var5 = ((Holder<?>) entry.getKey()).unwrapKey().map(resourceKey -> resourceKey.identifier().toString()).orElse("");
                String string = ((Enchantment) ((Holder<?>) entry.getKey()).value()).description().getString();
                if (ServerAmounts.containsAny(var5 + " " + string, "bulldozer", "бульдозер")) {
                    if (entry.getIntValue() >= 2) {
                        return BULLDOZER_II;
                    }
                    bulldozerLevel = BULLDOZER_I;
                }
            }
            return bulldozerLevel != STANDARD ? bulldozerLevel : detect(AuctionLore.combined(stack));
        } else {
            return STANDARD;
        }
    }

    private BulldozerLevel(int bulldozerLevel, int maximumBlocksPerBreak) {
        this.bulldozerLevel = bulldozerLevel;
        this.maximumBlocksPerBreak = maximumBlocksPerBreak;
    }

    public int maximumBlocksPerBreak() {
        return this.maximumBlocksPerBreak;
    }

    static BulldozerLevel detect(String var0) {
        Matcher matcher = BULLDOZER.matcher(ServerAmounts.normalize(var0));
        BulldozerLevel bulldozerLevel;
        for (bulldozerLevel = STANDARD; matcher.find(); bulldozerLevel = BULLDOZER_I) {
            String var3 = matcher.group(1);
            if ("ii".equalsIgnoreCase(var3) || "2".equals(var3)) {
                return BULLDOZER_II;
            }
        }
        return bulldozerLevel;
    }

    public int durabilityReserve(ItemStack stack, double var2) {
        if (stack != null && !stack.isEmpty() && stack.isDamageableItem()) {
            int var4 = (int) Math.ceil(stack.getMaxDamage() * Math.max(0.0, var2) / 100.0);
            return var4 + this.maximumBlocksPerBreak;
        } else {
            return 0;
        }
    }

    public String displayName() {
        return switch(this) {
            case BULLDOZER_II ->
                "Standard";
            case STANDARD ->
                "Бульдозер I (3x3x1)";
            case BULLDOZER_I ->
                "Бульдозер II (3x3x3)";
        };
    }

    public int bulldozerLevel() {
        return this.bulldozerLevel;
    }
}
