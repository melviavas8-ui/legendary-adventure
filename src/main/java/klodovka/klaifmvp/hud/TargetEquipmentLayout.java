package klodovka.klaifmvp.hud;

record TargetEquipmentLayout(float width, float ringCenterX) {

    static final float GAP = 12.0F;

    static final float RIGHT_PADDING = 4.0F;

    static final float ITEM_STEP = 13.0F;

    static final float CONTENT_X = 61.0F;

    static final float ITEM_SIZE = 12.5F;

    static final float RING_EXTENT = 29.5F;

    static final float RING_DIAMETER = 43.0F;

    static TargetEquipmentLayout measure(float var0, int var1) {
        float var2 = var1 > 0 ? itemX(var1 - 1) + 12.5F : 61.0F;
        float var3 = Math.max(61.0F + var0, var2);
        float ringCenterX = var3 + 12.0F + 29.5F;
        return new TargetEquipmentLayout(ringCenterX + 29.5F + 4.0F, ringCenterX);
    }

    static float itemX(int var0) {
        return 61.0F + var0 * 13.0F;
    }
}
