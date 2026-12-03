package klodovka.klaifmvp.autobuy;

public class AuctionItemMarker {

    public Type type;

    public String value;

    public String key;

    @Override
    public String toString() {
        return this.type + "{" + this.key + (this.value == null ? "" : "=" + this.value) + "}";
    }

    public static AuctionItemMarker customData(String key, String var1) {
        return new AuctionItemMarker(Type.CUSTOM_DATA, key, var1);
    }

    public static AuctionItemMarker customEnch(String key) {
        return new AuctionItemMarker(Type.CUSTOM_ENCH, key, null);
    }

    public AuctionItemMarker(Type type, String key, String value) {
        this.type = type;
        this.key = key;
        this.value = value;
    }

    public static AuctionItemMarker pbv(String key, String var1) {
        return new AuctionItemMarker(Type.PBV, key, var1);
    }

    public AuctionItemMarker() {
    }

    public static enum Type {

        PBV, CUSTOM_ENCH, CUSTOM_DATA
    }
}
