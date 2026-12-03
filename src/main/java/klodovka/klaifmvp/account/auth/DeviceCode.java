package klodovka.klaifmvp.account.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.net.URI;
import java.time.Duration;

public record DeviceCode(String device, String user, URI uri, Duration expire, Duration interval) {

    // $VF: Removed empty exception range
    public static DeviceCode fromJson(JsonObject json) {
        try {
            String stringOrThrow = AuthJson.getStringOrThrow(json, "device_code");
            String stringOrThrow2 = AuthJson.getStringOrThrow(json, "user_code");
            String stringOrThrow3 = AuthJson.getStringOrThrow(json, "verification_uri");
            URI serverAuthority = new URI(stringOrThrow3).parseServerAuthority();
            if (!"https".equals(serverAuthority.getScheme())) {
                throw new IllegalStateException("Invalid URL scheme: " + serverAuthority);
            } else {
                long longOrThrow = AuthJson.getLongOrThrow(json, "expires_in");
                Duration duration = Duration.ofSeconds(longOrThrow);
                if (!duration.isNegative() && !duration.isZero() && duration.toDays() <= 2L) {
                    long longOrThrow2 = AuthJson.getLongOrThrow(json, "interval");
                    Duration duration2 = Duration.ofSeconds(longOrThrow2);
                    if (!duration2.isNegative() && !duration2.isZero() && duration2.compareTo(duration) < 0) {
                        return new DeviceCode(stringOrThrow, stringOrThrow2, serverAuthority, duration, duration2);
                    } else {
                        throw new IllegalStateException("Invalid interval (with expire of " + duration + ": " + duration2 + " (" + longOrThrow2 + ")");
                    }
                } else {
                    throw new IllegalStateException("Invalid expire: " + duration + " (" + longOrThrow + ")");
                }
            }
        } catch (Throwable failure) {
            throw new JsonParseException("Unable to parse DeviceAuth: ", failure);
        }
    }

    @Override
    public String toString() {
        return "DeviceAuth[redacted]";
    }
}
