package klodovka.klaifmvp.profile;

import java.lang.System.Logger.Level;
import java.util.HashMap;
import java.util.Map;

public class UserProfile {

    private static final UserProfile instance = new UserProfile();

    private final Map<String, String> cache = new HashMap<>();

    private boolean nativeFailed = false;

    public static UserProfile getInstance() {
        return instance;
    }

    private UserProfile() {
        try {
            this.cache.put("username", this.getUsername());
            this.cache.put("hwid", this.getHwid());
            this.cache.put("role", this.getRole());
            this.cache.put("uid", this.getUid());
            this.cache.put("subTime", this.getSubsTime());
        } catch (Throwable failure) {
            System.getLogger(UserProfile.class.getName()).log(Level.WARNING, "Native profile unavailable; using offline profile", failure);
            this.nativeFailed = true;
            this.cache.put("username", "KODEK");
            this.cache.put("hwid", "hwid-1231294809786-2348786");
            this.cache.put("role", "Admin");
            this.cache.put("uid", "777");
            this.cache.put("subTime", "2025-24-05");
        }
    }

    private String getUsername() {
        return DevelopmentProfile.VALUES.getOrDefault("username", "");
    }

    private String getHwid() {
        return DevelopmentProfile.VALUES.getOrDefault("hwid", "");
    }

    private String getRole() {
        return DevelopmentProfile.VALUES.getOrDefault("role", "");
    }

    private String getUid() {
        return DevelopmentProfile.VALUES.getOrDefault("uid", "");
    }

    private String getSubsTime() {
        return DevelopmentProfile.VALUES.getOrDefault("subTime", "");
    }

    public String profile(String var1) {
        return this.cache.getOrDefault(var1, "");
    }

    public boolean hasNativeSubscriptionData() {
        String var1 = this.cache.get("username");
        String var2 = this.cache.get("subTime");
        return !this.nativeFailed && var1 != null && !var1.isBlank() && var2 != null && !var2.isBlank();
    }

    public String username() {
        String var1 = this.profile("username");
        return var1 != null && !var1.isBlank() ? var1 : "KODEK";
    }

    public String uid() {
        String var1 = this.profile("uid");
        return var1 != null && !var1.isBlank() ? var1 : "0";
    }
}
