package klodovka.klaifmvp.cosmetic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class AnimatedCosmeticModel {

    private final Map<String, Clip> clips;

    private final boolean head;

    private final List<Bone> bones;

    private Vector3f blend(String var1, float var2, float var3, float var4, int var5) {
        Clip clip = this.clip("idle", "main", "afk", "anim", "animation");
        Clip clip2 = this.clip("moving", "walk", "walking", "run");
        Clip clip3 = this.clip("elytra", "flying", "fly");
        Vector3f vector = sample(clip, var1, var2, var5);
        if (clip2 != null) {
            vector.lerp(sample(clip2, var1, var2, var5), Math.clamp(var3, 0.0F, 1.0F));
        }
        if (clip3 != null) {
            vector.lerp(sample(clip3, var1, var2, var5), Math.clamp(var4, 0.0F, 1.0F));
        }
        return vector;
    }

    private static Vector3f vector(JsonElement element, float var1) {
        if (element == null) {
            return new Vector3f(var1);
        } else if (element.isJsonObject()) {
            JsonObject asJsonObject = element.getAsJsonObject();
            return vector(asJsonObject.has("post") ? asJsonObject.get("post") : (asJsonObject.has("vector") ? asJsonObject.get("vector") : asJsonObject.get("pre")), var1);
        } else {
            JsonArray asJsonArray = element.getAsJsonArray();
            return new Vector3f(asJsonArray.get(0).getAsFloat(), asJsonArray.get(1).getAsFloat(), asJsonArray.get(2).getAsFloat());
        }
    }

    private static void cube(JsonObject json, float var1, float var2, List<Quad> quads) {
        Vector3f vector2 = vector(json.get("origin"), 0.0F);
        Vector3f vector3 = vector(json.get("size"), 0.0F);
        float var6 = json.has("inflate") ? json.get("inflate").getAsFloat() : 0.0F;
        float var7 = vector2.x - var6;
        float var8 = vector2.y - var6;
        float var9 = vector2.z - var6;
        float var10 = vector2.x + vector3.x + var6;
        float var11 = vector2.y + vector3.y + var6;
        float var12 = vector2.z + vector3.z + var6;
        Matrix4f matrix = new Matrix4f();
        int color = json.has("color") ? json.get("color").getAsInt() | 0xFF000000 : -1;
        boolean luminous = json.has("luminous") && json.get("luminous").getAsBoolean();
        around(matrix, vector(json.get("pivot"), 0.0F), vector(json.get("rotation"), 0.0F), new Vector3f(1.0F));
        JsonElement element = json.get("uv");
        if (element != null) {
            JsonObject json2;
            if (element.isJsonObject()) {
                json2 = element.getAsJsonObject();
            } else {
                JsonArray asJsonArray = element.getAsJsonArray();
                float asFloat = asJsonArray.get(0).getAsFloat();
                float asFloat2 = asJsonArray.get(1).getAsFloat();
                float var21 = vector3.x;
                float var22 = vector3.y;
                float var23 = vector3.z;
                json2 = new JsonObject();
                face(json2, "up", asFloat + var23, asFloat2, var21, var23);
                face(json2, "down", asFloat + var23 + var21, asFloat2, var21, var23);
                face(json2, "north", asFloat + var23, asFloat2 + var23, var21, var22);
                face(json2, "south", asFloat + var23 + var21 + var23, asFloat2 + var23, var21, var22);
                face(json2, "west", asFloat, asFloat2 + var23, var23, var22);
                face(json2, "east", asFloat + var23 + var21, asFloat2 + var23, var23, var22);
            }
            for (Entry entry : json2.entrySet()) {
                String key = (String) entry.getKey();
                float[][] matrix2 = switch(key) {
                    case "north" ->
                        new float[][] { { var10, var11, var9 }, { var7, var11, var9 }, { var7, var8, var9 }, { var10, var8, var9 } };
                    case "south" ->
                        new float[][] { { var7, var11, var12 }, { var10, var11, var12 }, { var10, var8, var12 }, { var7, var8, var12 } };
                    case "east" ->
                        new float[][] { { var10, var11, var12 }, { var10, var11, var9 }, { var10, var8, var9 }, { var10, var8, var12 } };
                    case "west" ->
                        new float[][] { { var7, var11, var9 }, { var7, var11, var12 }, { var7, var8, var12 }, { var7, var8, var9 } };
                    case "up" ->
                        new float[][] { { var7, var11, var9 }, { var10, var11, var9 }, { var10, var11, var12 }, { var7, var11, var12 } };
                    case "down" ->
                        new float[][] { { var7, var8, var12 }, { var10, var8, var12 }, { var10, var8, var9 }, { var7, var8, var9 } };
                    default ->
                        throw new IllegalArgumentException((String) entry.getKey());
                };
                ArrayList<Vector3f> vectors = new ArrayList();
                for (float[] values : matrix2) {
                    vectors.add(new Vector3f(values).mulPosition(matrix));
                }
                if (!(new Vector3f((Vector3fc) vectors.get(1)).sub((Vector3fc) vectors.get(0))
                    .cross(new Vector3f((Vector3fc) vectors.get(2)).sub((Vector3fc) vectors.get(0)))
                    .lengthSquared() < 1.0E-10F)) {
                    JsonObject asJsonObject = ((JsonElement) entry.getValue()).getAsJsonObject();
                    JsonArray asJsonArray2 = asJsonObject.getAsJsonArray("uv");
                    JsonArray asJsonArray3 = asJsonObject.getAsJsonArray("uv_size");
                    float var40 = asJsonArray2.get(0).getAsFloat() / var1;
                    float var26 = asJsonArray2.get(1).getAsFloat() / var2;
                    float var27 = asJsonArray3.get(0).getAsFloat() / var1;
                    float var28 = asJsonArray3.get(1).getAsFloat() / var2;
                    quads.add(new Quad(List.copyOf(vectors), new float[] { var40, var26, var40 + var27, var26, var40 + var27, var26 + var28, var40, var26 + var28 }, color, luminous));
                }
            }
        }
    }

    private static void face(JsonObject json, String var1, float var2, float var3, float var4, float var5) {
        JsonObject json2 = new JsonObject();
        JsonArray array = new JsonArray();
        array.add(var2);
        array.add(var3);
        JsonArray array2 = new JsonArray();
        array2.add(var4);
        array2.add(var5);
        json2.add("uv", array);
        json2.add("uv_size", array2);
        json.add(var1, json2);
    }

    public AnimatedCosmeticModel(String var1, boolean head) {
        this.head = head;
        try {
            try (InputStream resourceAsStream = AnimatedCosmeticModel.class.getResourceAsStream("/assets/daamky/cosmetics/" + var1 + ".json")) {
                if (resourceAsStream == null) {
                    throw new IllegalStateException("Missing cosmetic: " + var1);
                }
                JsonObject asJsonObject = JsonParser.parseReader(new InputStreamReader(resourceAsStream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
                JsonObject json = asJsonObject.has("geometry") ? asJsonObject.getAsJsonObject("geometry") : asJsonObject.getAsJsonArray("minecraft:geometry")
                    .get(0)
                    .getAsJsonObject();
                JsonObject asJsonObject2 = json.getAsJsonObject("description");
                float asFloat = asJsonObject2.get("texture_width").getAsFloat();
                float asFloat2 = asJsonObject2.get("texture_height").getAsFloat();
                ArrayList<Bone> bones = new ArrayList();
                HashMap<String, Integer> map = new HashMap();
                for (JsonElement element : json.getAsJsonArray("bones")) {
                    JsonObject asJsonObject3 = element.getAsJsonObject();
                    String asString = asJsonObject3.get("name").getAsString();
                    int parent = asJsonObject3.has("parent") ? (Integer) map.get(asJsonObject3.get("parent").getAsString()) : -1;
                    ArrayList<Quad> quads = new ArrayList();
                    if (asJsonObject3.has("cubes")) {
                        for (JsonElement element2 : asJsonObject3.getAsJsonArray("cubes")) {
                            cube(element2.getAsJsonObject(), asFloat, asFloat2, quads);
                        }
                    }
                    if (asJsonObject3.has("quads")) {
                        for (JsonElement element3 : asJsonObject3.getAsJsonArray("quads")) {
                            JsonObject asJsonObject4 = element3.getAsJsonObject();
                            JsonArray asJsonArray = asJsonObject4.getAsJsonArray("points");
                            JsonArray asJsonArray2 = asJsonObject4.getAsJsonArray("uv");
                            if (asJsonArray.size() != 4 || asJsonArray2.size() != 8) {
                                throw new IllegalArgumentException("A cosmetic quad needs four vertices and UV pairs");
                            }
                            ArrayList<Vector3f> vectors = new ArrayList(4);
                            for (JsonElement element4 : asJsonArray) {
                                vectors.add(vector(element4, 0.0F));
                            }
                            float[] values = new float[8];
                            for (int index = 0; index < values.length; index++) {
                                values[index] = asJsonArray2.get(index).getAsFloat();
                            }
                            quads.add(new Quad(List.copyOf(vectors), values));
                        }
                    }
                    map.put(asString, bones.size());
                    bones.add(new Bone(
                        asString, 
                        parent, 
                        vector(asJsonObject3.get("pivot"), 0.0F), 
                        vector(asJsonObject3.get("rotation"), 0.0F), 
                        List.copyOf(quads)));
                }
                this.bones = List.copyOf(bones);
                HashMap<String, Clip> map2 = new HashMap();
                JsonObject asJsonObject5 = asJsonObject.getAsJsonObject("animations");
                if (asJsonObject5 == null && var1.startsWith("imported/")) {
                    String var32 = "/assets/daamky/cosmetics/" + var1.substring(0, var1.lastIndexOf(47)) + "/animation.json";
                    try (InputStream resourceAsStream2 = AnimatedCosmeticModel.class.getResourceAsStream(var32)) {
                        if (resourceAsStream2 != null) {
                            asJsonObject5 = JsonParser.parseReader(new InputStreamReader(resourceAsStream2, StandardCharsets.UTF_8))
                                .getAsJsonObject()
                                .getAsJsonObject("animations");
                        }
                    }
                }
                if (asJsonObject5 != null) {
                    for (Entry entry : asJsonObject5.entrySet()) {
                        JsonObject asJsonObject6 = ((JsonElement) entry.getValue()).getAsJsonObject();
                        float duration = asJsonObject6.has("animation_length") ? asJsonObject6.get("animation_length").getAsFloat() : 1.0F;
                        HashMap<String, Track> map3 = new HashMap();
                        JsonObject asJsonObject7 = asJsonObject6.getAsJsonObject("bones");
                        if (asJsonObject7 != null) {
                            for (Entry entry2 : asJsonObject7.entrySet()) {
                                JsonObject asJsonObject8 = ((JsonElement) entry2.getValue()).getAsJsonObject();
                                map3.put((String) entry2.getKey(), new Track(keys(asJsonObject8.get("rotation"), duration), keys(asJsonObject8.get("scale"), duration), keys(asJsonObject8.get("position"), duration)));
                            }
                            map2.put(((String) entry.getKey()).substring(((String) entry.getKey()).lastIndexOf(46) + 1)
                                .toLowerCase(Locale.ROOT), new Clip(duration, Map.copyOf(map3)));
                        }
                    }
                }
                this.clips = Map.copyOf(map2);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot read original cosmetic: " + var1, failure);
        }
    }

    public List<Draw> frame(float var1, float var2, float var3) {
        return this.frame(var1, var2, var3, Map.of());
    }

    private static void around(Matrix4f matrix, Vector3f vector, Vector3f vector2, Vector3f vector3) {
        float var4 = (float) (Math.PI / 180.0);
        matrix.translate(vector)
            .rotateZYX(-vector2.z * var4, vector2.y * var4, -vector2.x * var4)
            .scale(vector3)
            .translate(-vector.x, -vector.y, -vector.z);
    }

    private static List<Key> keys(JsonElement element, float time) {
        if (element == null) {
            return List.of();
        } else if (element.isJsonArray()) {
            return List.of(new Key(0.0F, vector(element, 0.0F)));
        } else if (element.isJsonPrimitive()) {
            return List.of(new Key(0.0F, new Vector3f(element.getAsFloat())));
        } else if (!element.isJsonObject()) {
            return List.of();
        } else {
            JsonObject asJsonObject = element.getAsJsonObject();
            if (!asJsonObject.has("vector") && !asJsonObject.has("post") && !asJsonObject.has("pre")) {
                ArrayList<Key> keies = new ArrayList();
                for (Entry entry : asJsonObject.entrySet()) {
                    try {
                        keies.add(new Key(Float.parseFloat((String) entry.getKey()), vector((JsonElement) entry.getValue(), 0.0F)));
                    } catch (NumberFormatException failure) {
                    }
                }
                keies.sort(Comparator.comparingDouble(Key::time));
                if (keies.size() > 1 && ((Key) keies.getLast()).time >= time) {
                    keies.set(keies.size() - 1, new Key(time, new Vector3f(((Key) keies.getFirst()).value)));
                }
                return List.copyOf(keies);
            } else {
                return List.of(new Key(0.0F, vector(element, 0.0F)));
            }
        }
    }

    private List<Draw> frameAt(float var1, float var2, float var3, Map<String, List<Quad>> map, Matrix4f matrix) {
        ArrayList<Matrix4f> matrixs = new ArrayList();
        ArrayList<Draw> draws = new ArrayList();
        for (Bone bone : this.bones) {
            Matrix4f matrix2 = new Matrix4f((Matrix4fc) (bone.parent < 0 ? matrix : (Matrix4fc) matrixs.get(bone.parent)));
            Vector3f vector = this.blend(bone.name, var1, var2, var3, 0).add(bone.rotation);
            matrix2.translate(this.blend(bone.name, var1, var2, var3, 2));
            around(matrix2, bone.pivot, vector, this.blend(bone.name, var1, var2, var3, 1));
            matrixs.add(matrix2);
            var orDefault = map.getOrDefault(bone.name, bone.quads);
            if (!orDefault.isEmpty()) {
                draws.add(new Draw(matrix2, orDefault));
            }
        }
        return List.copyOf(draws);
    }

    private Clip clip(String... values) {
        for (String var5 : values) {
            if (this.clips.containsKey(var5)) {
                return this.clips.get(var5);
            }
        }
        for (String var11 : values) {
            for (Entry entry : this.clips.entrySet()) {
                if (((String) entry.getKey()).endsWith("." + var11)) {
                    return (Clip) entry.getValue();
                }
            }
        }
        return values.length > 0 && values[0].equals("idle") && !this.clips.isEmpty() ? this.clips.values().iterator().next() : null;
    }

    public List<Draw> frame(float var1, float var2, float var3, Map<String, List<Quad>> map) {
        Matrix4f matrix = new Matrix4f().translate(0.0F, this.head ? -0.505F : 1.5F, this.head ? 0.0F : 0.055F)
            .scale(0.0625F, -0.0625F, 0.0625F);
        return this.frameAt(var1, var2, var3, map, matrix);
    }

    private static Vector3f sample(Clip clip, String var1, float var2, int var3) {
        Track track = clip == null ? null : clip.tracks.get(var1);
        List list;
        if (track == null) {
            list = List.of();
        } else {
            switch(var3) {
                case 1:
                    list = track.scale;
                    break;
                case 2:
                    list = track.position;
                    break;
                default:
                    list = track.rotation;
            }
        }
        var list2 = list;
        if (list2.isEmpty()) {
            return new Vector3f(var3 == 1 ? 1.0F : 0.0F);
        } else if (list2.size() == 1) {
            return new Vector3f(((Key) list2.getFirst()).value);
        } else {
            float var6 = var2 % clip.duration;
            if (var6 < 0.0F) {
                var6 += clip.duration;
            }
            for (int index = 1; index < list2.size(); index++) {
                Key key = (Key) list2.get(index - 1);
                Key key2 = (Key) list2.get(index);
                if (var6 <= key2.time) {
                    return new Vector3f(key.value).lerp(key2.value, Math.clamp((var6 - key.time) / (key2.time - key.time), 0.0F, 1.0F));
                }
            }
            Key last = (Key) list2.getLast();
            Key first = (Key) list2.getFirst();
            float var12 = clip.duration - last.time + first.time;
            return new Vector3f(last.value).lerp(first.value, var12 > 0.0F ? (var6 - last.time) / var12 : 0.0F);
        }
    }

    public List<Draw> frameAt(float var1, float var2, float var3, Matrix4f matrix) {
        return this.frameAt(var1, var2, var3, Map.of(), matrix);
    }

    record Bone(String name, int parent, Vector3f pivot, Vector3f rotation, List<Quad> quads) {
    }

    record Clip(float duration, Map<String, Track> tracks) {
    }

    public record Draw(Matrix4f transform, List<Quad> quads) {
    }

    record Key(float time, Vector3f value) {
    }

    public record Quad(List<Vector3f> points, float[] uv, int color, boolean luminous) {

        public Quad(List<Vector3f> vectors, float[] values) {
            this(vectors, values, -1, false);
        }
    }

    record Track(List<Key> rotation, List<Key> scale, List<Key> position) {
    }
}
