package klodovka.klaifmvp.music;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

public final class DeezerArtworkClient {

    private static byte[] read(HttpClient httpClient, URI uRI, int var2) throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(uRI).timeout(Duration.ofSeconds(6L)).GET().build();
        HttpResponse httpResponse = httpClient.send(httpRequest, BodyHandlers.ofInputStream());
        byte[] bytes;
        try (InputStream inputStream = (InputStream) httpResponse.body()) {
            if (httpResponse.statusCode() != 200) {
                throw new IOException("Artwork HTTP " + httpResponse.statusCode());
            }
            byte[] nBytes = inputStream.readNBytes(var2 + 1);
            if (nBytes.length > var2) {
                throw new IOException("Artwork response too large");
            }
            bytes = nBytes;
        }
        return bytes;
    }

    public static String find(HttpClient httpClient, String var1, String var2, long var3) throws IOException, InterruptedException {
        String var5 = URLEncoder.encode("artist:\"" + var2.replace("\"", "") + "\" track:\"" + var1.replace("\"", "") + "\"", StandardCharsets.UTF_8);
        byte[] bytes = read(httpClient, URI.create("https://api.deezer.com/search?limit=10&q=" + var5), 500000);
        JsonObject asJsonObject = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        if (!asJsonObject.has("data")) {
            return "";
        } else {
            for (JsonElement element : asJsonObject.getAsJsonArray("data")) {
                JsonObject asJsonObject2 = element.getAsJsonObject();
                if (TrackMatcher.matches(
                    var1, 
                    var2, 
                    var3, 
                    asJsonObject2.get("title")
                    .getAsString(), 
                    asJsonObject2.getAsJsonObject("artist")
                    .get("name")
                    .getAsString(), 
                    asJsonObject2.get("duration")
                    .getAsDouble())) {
                    URI uRI = URI.create(asJsonObject2.getAsJsonObject("album").get("cover_medium").getAsString());
                    if ("https".equals(uRI.getScheme()) && "cdn-images.dzcdn.net".equals(uRI.getHost())) {
                        return ArtworkImageNormalizer.normalize(Base64.getEncoder().encodeToString(read(httpClient, uRI, 2097152)));
                    }
                }
            }
            return "";
        }
    }
}
