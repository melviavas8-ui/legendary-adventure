package klodovka.klaifmvp.minigame.chicken;

public enum WeaponType {

    AK("ak", "AK-47", "АВТОМАТ", 30, 20, 40, 1.4F), DEAGLE("deagle", "DESERT EAGLE", "ПОЛУАВТОМАТ", 7, 40, 100, 1.6F), SHOTGUN("shotgun", "PUMP SHOTGUN", "7 ДРОБИН", 6, 10, 20, 1.9F);

    private final String label;

    private final String description;

    private final String id;

    private final int body;

    private final int magazine;

    private final int head;

    private final float reload;

    public String label() {
        return this.label;
    }

    public int head() {
        return this.head;
    }

    public WeaponType next(int var1) {
        return values()[Math.floorMod(this.ordinal() + var1, values().length)];
    }

    public float reload() {
        return this.reload;
    }

    public static WeaponType byId(String var0) {
        for (WeaponType weaponType : values()) {
            if (weaponType.id.equals(var0)) {
                return weaponType;
            }
        }
        return AK;
    }

    public String description() {
        return this.description;
    }

    public String id() {
        return this.id;
    }

    private WeaponType(String id, String label, String description, int magazine, int body, int head, float reload) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.magazine = magazine;
        this.body = body;
        this.head = head;
        this.reload = reload;
    }

    public int body() {
        return this.body;
    }

    public int magazine() {
        return this.magazine;
    }
}
