package klodovka.klaifmvp.automation;

public final class TradeActions {

    public static TradeAction tradeAction(
        int var0, 
        int var1, 
        int var2, 
        int var3, 
        boolean var4, 
        boolean var5, 
        boolean var6, 
        boolean var7, 
        boolean var8, 
        boolean var9, 
        boolean var10, 
        boolean var11) {
        if (var7 && var10 && var11) {
            return TradeAction.SELL_BLOCKS;
        } else if (var6 && var1 >= 9) {
            return TradeAction.CRAFT_BLOCKS;
        } else if (!var8 || !var5 || var1 <= 0 && var2 <= 0) {
            if (var0 >= var3) {
                return TradeAction.TRADE;
            } else if (var4 && var9) {
                return TradeAction.BUY_EMERALDS;
            } else {
                return !var5 || var1 <= 0 && var2 <= 0 ? TradeAction.WAIT : TradeAction.DEPOSIT_GOLD;
            }
        } else {
            return TradeAction.DEPOSIT_GOLD;
        }
    }

    private TradeActions() {
    }

    public static CrafterAction crafterAction(int var0, int var1, int var2, int var3, boolean var4, boolean var5, boolean var6) {
        if (!var4 || !var6 || var0 <= 0 || var0 < 64 && (var5 || var1 >= 1 && (var2 >= 8 || var3 >= 9))) {
            if (var1 >= 1 && var2 >= 8) {
                return CrafterAction.CRAFT_APPLE;
            } else if (var2 < 8 && var3 >= 9) {
                return CrafterAction.CRAFT_GOLD_BLOCK;
            } else if (var5) {
                return var1 < 1 ? CrafterAction.TAKE_APPLES : CrafterAction.TAKE_GOLD;
            } else {
                return CrafterAction.WAIT;
            }
        } else {
            return CrafterAction.SELL;
        }
    }

    public static enum CrafterAction {

        SELL,
        CRAFT_APPLE,
        CRAFT_GOLD_BLOCK,
        TAKE_APPLES,
        TAKE_GOLD,
        WAIT
    }

    public static enum TradeAction {

        SELL_BLOCKS,
        CRAFT_BLOCKS,
        DEPOSIT_GOLD,
        TRADE,
        BUY_EMERALDS,
        WAIT
    }
}
