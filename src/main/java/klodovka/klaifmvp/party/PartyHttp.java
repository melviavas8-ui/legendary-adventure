package klodovka.klaifmvp.party;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Map.Entry;

final class PartyHttp {

    private static boolean isSuccess(JsonObject json) {
        return json.has("status") && "success".equalsIgnoreCase(json.get("status").getAsString());
    }

    static JsonObject get(String var0, Map<String, String> map) throws IOException {
        StringBuilder textBuilder = new StringBuilder("?");
        textBuilder.append("api_key=").append(encode(PartyConfig.apiKey()));
        if (map != null) {
            for (Entry entry : map.entrySet()) {
                if (entry.getValue() != null && !((String) entry.getValue()).isBlank()) {
                    textBuilder.append('&').append(encode((String) entry.getKey())).append('=').append(encode((String) entry.getValue()));
                }
            }
        }
        HttpURLConnection httpURLConnection = open(var0 + textBuilder, "GET");
        return read(httpURLConnection);
    }

    private PartyHttp() {
    }

    private static HttpURLConnection open(String var0, String var1) throws IOException {
        if (!PartyConfig.configured()) {
            throw new IOException("Пати не настроено: укажи PARTY_API_KEY");
        } else {
            String var2 = var0.startsWith("/") ? var0 : "/" + var0;
            URI uRI = URI.create(PartyConfig.apiUrl().replaceAll("/+$", "") + var2);
            HttpURLConnection httpURLConnection = (HttpURLConnection) uRI.toURL().openConnection();
            httpURLConnection.setRequestMethod(var1);
            httpURLConnection.setConnectTimeout(5000);
            httpURLConnection.setReadTimeout(8000);
            httpURLConnection.setUseCaches(false);
            return httpURLConnection;
        }
    }

    static JsonObject post(String var0, JsonObject json) throws IOException {
        JsonObject json2 = json == null ? new JsonObject() : json.deepCopy();
        json2.addProperty("api_key", PartyConfig.apiKey());
        HttpURLConnection httpURLConnection = open(var0, "POST");
        httpURLConnection.setDoOutput(true);
        httpURLConnection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        try (OutputStream outputStream = httpURLConnection.getOutputStream()) {
            outputStream.write(json2.toString().getBytes(StandardCharsets.UTF_8));
        }
        return read(httpURLConnection);
    }

    private static JsonObject read(HttpURLConnection httpURLConnection) throws IOException {
        int responseCode = httpURLConnection.getResponseCode();
        InputStream inputStream = responseCode >= 400 ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream();
        String var3 = inputStream == null ? "" : readBody(inputStream);
        httpURLConnection.disconnect();
        JsonObject json;
        try {
            json = var3.isBlank() ? new JsonObject() : JsonParser.parseString(var3).getAsJsonObject();
        } catch (RuntimeException failure) {
            throw new IOException("Пати-сервер вернул некорректный ответ (HTTP " + responseCode + ")", failure);
        }
        if (responseCode == 200 && isSuccess(json)) {
            return json;
        } else {
            String var5 = json.has("message") && 
                !json.get("message")
                .isJsonNull() ? json.get("message")
                .getAsString() : "Ошибка пати-сервера (HTTP " + responseCode + ")";
            throw new IOException(var5);
        }
    }

    private static String encode(String var0) {
        return URLEncoder.encode(var0 == null ? "" : var0, StandardCharsets.UTF_8);
    }

    private static String readBody(InputStream inputStream) throws IOException {
        String var4;
        try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder textBuilder = new StringBuilder();
            String var3;
            while ((var3 = bufferedReader.readLine()) != null) {
                textBuilder.append(var3);
            }
            var4 = textBuilder.toString();
        }
        return var4;
    }
}
