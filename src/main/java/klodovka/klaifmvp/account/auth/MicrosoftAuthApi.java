package klodovka.klaifmvp.account.auth;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class MicrosoftAuthApi {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(MicrosoftAuthConfig.TIMEOUT)
        .version(Version.HTTP_2)
        .followRedirects(Redirect.NEVER)
        .executor(MicrosoftAuthConfig.executor())
        .build();

    private static final HttpClient CLIENT_SYNC = HttpClient.newBuilder()
        .connectTimeout(MicrosoftAuthConfig.TIMEOUT)
        .version(Version.HTTP_2)
        .followRedirects(Redirect.NEVER)
        .executor(Runnable::run)
        .build();

    public static CompletableFuture<XboxToken> xblToXsts(String var0, String var1) {
        JsonObject json = new JsonObject();
        JsonObject json2 = new JsonObject();
        JsonArray array = new JsonArray();
        array.add(var0);
        json2.add("UserTokens", array);
        json2.addProperty("SandboxId", "RETAIL");
        json.add("Properties", json2);
        json.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        json.addProperty("TokenType", "JWT");
        String var5 = AuthJson.GSON.toJson(json);
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://xsts.auth.xboxlive.com/xsts/authorize"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var5))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var3x = httpResponse.statusCode();
                if (var3x == 401) {
                    try {
                        JsonObject json3 = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                        long longOrThrow = AuthJson.getLongOrThrow(json3, "XErr");
                        if (longOrThrow == 2148916233L) {
                            throw new FriendlyAuthException("XErr from 401 status: 2148916233 (No Xbox linked)", "ias.error.noXbox");
                        } else if (longOrThrow == 2148916235L) {
                            throw new FriendlyAuthException("XErr from 401 status: 2148916235 (Xbox not available)", "ias.error.xboxAvailable");
                        } else if (longOrThrow != 2148916236L && longOrThrow != 2148916237L && longOrThrow != 2148916238L) {
                            throw new RuntimeException("Unknown XErr from 401 status: " + longOrThrow);
                        } else {
                            throw new FriendlyAuthException("XErr from 401 status: " + longOrThrow + " (Non-adult)", "ias.error.xboxAdult");
                        }
                    } catch (Throwable failure) {
                        throw new IllegalArgumentException("Invalid status code: 401", failure);
                    }
                } else if (var3x != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var3x);
                } else {
                    JsonObject json4 = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json4, "Response is null");
                    XboxToken xboxToken = XboxToken.fromJson(json4);
                    if (var1 != null && !var1.equals(xboxToken.hash())) {
                        throw new IllegalStateException("Mismatching XBL and XSTS user hashes.");
                    } else {
                        return xboxToken;
                    }
                }
            } catch (Throwable failure2) {
                String var4x = "Unable to convert Xbox Live (XBL) token to Xbox Secure Token Service (XSTS) token (" + httpResponse + " with " + httpResponse.headers() + "): ";
                String var9 = var4x.replace(var0, "[XBL]");
                if (var1 != null) {
                    var9 = var9.replace(var1, "[HASH]");
                }
                throw new RuntimeException(var9, failure2);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<OAuthTokens> msacToMsaMsr(String var0, String var1) {
        String var2 = "client_id=54fd49e4-2103-4044-9603-2b028c814ec3&code=" + URLEncoder.encode(var0, StandardCharsets.UTF_8) + "&grant_type=authorization_code&redirect_uri=" + URLEncoder.encode(var1, StandardCharsets.UTF_8) + "&scope=XboxLive.signin%20XboxLive.offline_access";
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://login.live.com/oauth20_token.srf"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Accept", "application/json")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var2))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var2x = httpResponse.statusCode();
                if (var2x != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var2x);
                } else {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json, "Response is null");
                    return OAuthTokens.fromJson(json);
                }
            } catch (Throwable failure) {
                String var3 = "Unable to convert Microsoft Authentication Code (MSAC) to Microsoft Access (MSA) and Microsoft Refresh (MSR) tokens (" + httpResponse + " with " + httpResponse.headers() + "): ";
                var3 = var3.replace(var0, "[MSAC]");
                throw new RuntimeException(var3, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<MinecraftProfile> nameToMcp(String var0) {
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(var0, StandardCharsets.UTF_8)))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .GET()
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var2 = httpResponse.statusCode();
                if (var2 != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var2);
                } else {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json, "Response is null");
                    return MinecraftProfile.fromJson(json);
                }
            } catch (Throwable failure) {
                throw new RuntimeException("Unable to obtain Minecraft profile by name '" + var0 + "' (" + httpResponse + " with " + httpResponse.headers() + "): ", failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<String> xstsToMca(String var0, String var1) {
        JsonObject json = new JsonObject();
        json.addProperty("identityToken", "XBL3.0 x=" + var1 + ";" + var0);
        String var3 = AuthJson.GSON.toJson(json);
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://api.minecraftservices.com/authentication/login_with_xbox"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var3))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var3x = httpResponse.statusCode();
                if (var3x != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var3x);
                } else {
                    JsonObject json2 = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json2, "Response is null");
                    return AuthJson.getStringOrThrow(json2, "access_token");
                }
            } catch (Throwable failure) {
                String var4 = "Unable to convert Xbox Secure Token Service (XSTS) token to Minecraft Access (MCA) token (" + httpResponse + " with " + httpResponse.headers() + "): ";
                var4 = var4.replace(var0, "[XSTS]");
                var4 = var4.replace(var1, "[HASH]");
                throw new RuntimeException(var4, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<XboxToken> msaToXbl(String var0) {
        JsonObject json = new JsonObject();
        JsonObject json2 = new JsonObject();
        json2.addProperty("AuthMethod", "RPS");
        json2.addProperty("SiteName", "user.auth.xboxlive.com");
        json2.addProperty("RpsTicket", "d=" + var0);
        json.add("Properties", json2);
        json.addProperty("RelyingParty", "http://auth.xboxlive.com");
        json.addProperty("TokenType", "JWT");
        String var3 = AuthJson.GSON.toJson(json);
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://user.auth.xboxlive.com/user/authenticate"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var3))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var2x = httpResponse.statusCode();
                if (var2x != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var2x);
                } else {
                    JsonObject json3 = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json3, "Response is null");
                    return XboxToken.fromJson(json3);
                }
            } catch (Throwable failure) {
                String var3x = "Unable to convert Microsoft Access (MSA) token to Xbox Live (XBL) token (" + httpResponse + " with " + httpResponse.headers() + "): ";
                var3x = var3x.replace(var0, "[MSA]");
                throw new RuntimeException(var3x, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static OAuthTokens dacToMsaMsr(String var0) {
        String var1 = "grant_type=urn:ietf:params:oauth:grant-type:device_code&client_id=54fd49e4-2103-4044-9603-2b028c814ec3&device_code=" + URLEncoder.encode(var0, StandardCharsets.UTF_8);
        HttpResponse httpResponse;
        try {
            httpResponse = CLIENT_SYNC.send(HttpRequest.newBuilder()
                .uri(URI.create("https://login.microsoftonline.com/consumers/oauth2/v2.0/token"))
                .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .timeout(MicrosoftAuthConfig.TIMEOUT)
                .POST(BodyPublishers.ofString(var1))
                .build(), BodyHandlers.ofString());
        } catch (Throwable failure) {
            throw new RuntimeException("Unable to send DAC request.", failure);
        }
        try {
            int var3 = httpResponse.statusCode();
            if (var3 != 200) {
                try {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson((String) httpResponse.body(), JsonObject.class);
                    String stringOrThrow = AuthJson.getStringOrThrow(json, "error");
                    if ("authorization_declined".equals(stringOrThrow)) {
                        throw new FriendlyAuthException("Cancelled: ", "ias.error.cancel");
                    } else if ("authorization_pending".equals(stringOrThrow) || "slow_down".equals(stringOrThrow)) {
                        throw new AuthenticationException(stringOrThrow);
                    } else if ("expired_token".equals(stringOrThrow)) {
                        throw new FriendlyAuthException("Device code expired", "ias.error.expired");
                    } else {
                        throw new IllegalStateException("Not pending auth.");
                    }
                } catch (Throwable failure2) {
                    throw new IllegalArgumentException("Invalid status code: " + var3, failure2);
                }
            } else {
                JsonObject json2 = (JsonObject) AuthJson.GSON.fromJson((String) httpResponse.body(), JsonObject.class);
                Objects.requireNonNull(json2, "Response is null");
                return OAuthTokens.fromJson(json2);
            }
        } catch (Throwable failure3) {
            String var4 = "Unable to convert Device Auth Code (DAC) to Microsoft Access (MSA) and Microsoft Refresh (MSR) tokens (" + httpResponse + " with " + httpResponse.headers() + "): ";
            var4 = var4.replace(var0, "[DAC]");
            throw new RuntimeException(var4, failure3);
        }
    }

    private MicrosoftAuthApi() {
        throw new AssertionError("No instances.");
    }

    public static CompletableFuture<OAuthTokens> msrToMsaMsr(String var0) {
        String var1 = "client_id=54fd49e4-2103-4044-9603-2b028c814ec3&refresh_token=" + URLEncoder.encode(var0, StandardCharsets.UTF_8) + "&grant_type=refresh_token&scope=XboxLive.signin%20XboxLive.offline_access";
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://login.live.com/oauth20_token.srf"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Accept", "application/json")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var1))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var2 = httpResponse.statusCode();
                if (var2 != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var2);
                } else {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json, "Response is null");
                    return OAuthTokens.fromJson(json);
                }
            } catch (Throwable failure) {
                String var3 = "Unable to convert Microsoft Refresh (MSR) token to Microsoft Access (MSA) and Microsoft Refresh (MSR) tokens (" + httpResponse + " with " + httpResponse.headers() + "): ";
                var3 = var3.replace(var0, "[MSR]");
                throw new RuntimeException(var3, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<MinecraftProfile> mcaToMcp(String var0) {
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://api.minecraftservices.com/minecraft/profile"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Authorization", "Bearer " + var0)
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .GET()
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var2 = httpResponse.statusCode();
                if (var2 == 404) {
                    throw new FriendlyAuthException("Profile 404", "ias.error.noProfile");
                } else if (var2 != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var2);
                } else {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json, "Response is null");
                    return MinecraftProfile.fromJson(json);
                }
            } catch (Throwable failure) {
                String var3 = "Unable to convert Minecraft Access (MCA) token to Minecraft Profile (MCP) (" + httpResponse + " with " + httpResponse.headers() + "): ";
                var3 = var3.replace(var0, "[MCA]");
                throw new RuntimeException(var3, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }

    public static CompletableFuture<DeviceCode> requestDac() {
        String var0 = "client_id=54fd49e4-2103-4044-9603-2b028c814ec3&scope=XboxLive.signin%20XboxLive.offline_access";
        return CLIENT.sendAsync(HttpRequest.newBuilder()
            .uri(URI.create("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode"))
            .header("User-Agent", "Daamky/IAS-auth (https://github.com/The-Fireplace-Minecraft-Mods/In-Game-Account-Switcher)")
            .header("Accept", "application/json")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .timeout(MicrosoftAuthConfig.TIMEOUT)
            .POST(BodyPublishers.ofString(var0))
            .build(), BodyHandlers.ofString())
            .thenApplyAsync(httpResponse -> {
            try {
                int var1 = httpResponse.statusCode();
                if (var1 != 200) {
                    throw new IllegalArgumentException("Invalid status code: " + var1);
                } else {
                    JsonObject json = (JsonObject) AuthJson.GSON.fromJson(httpResponse.body(), JsonObject.class);
                    Objects.requireNonNull(json, "Response is null");
                    return DeviceCode.fromJson(json);
                }
            } catch (Throwable failure) {
                String var2 = "Unable to request Device Auth Code (DAC) from (" + httpResponse + " with " + httpResponse.headers() + "): ";
                throw new RuntimeException(var2, failure);
            }
        }, MicrosoftAuthConfig.executor());
    }
}
