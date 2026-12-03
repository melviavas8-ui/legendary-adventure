package klodovka.klaifmvp.minigame.chicken;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ChickenGunSession implements AutoCloseable {

    private volatile String status;

    private final int port;

    private volatile Input input;

    private volatile List<String> map = List.of();

    private volatile Socket socket;

    private final Thread worker;

    private volatile boolean closed;

    private final String host;

    private final String name;

    private volatile Frames frames;

    private static final String KEY = "daamky_presence_26_2_v1";

    public List<String> map() {
        return this.map;
    }

    public ChickenGunSession(String name) {
        this(name, "177.3.221.70", 8768);
    }

    public void input(
        double forward, 
        double strafe, 
        double angle, 
        double pitch, 
        boolean fire, 
        boolean reload, 
        boolean jump, 
        boolean crouch, 
        boolean sprint, 
        boolean aim, 
        WeaponType weaponType, 
        int fireSeq, 
        int jumpSeq, 
        boolean active) {
        this.input = new Input(
            forward, 
            strafe, 
            angle, 
            pitch, 
            fire, 
            reload, 
            jump, 
            crouch, 
            sprint, 
            aim, 
            weaponType.id(), 
            fireSeq, 
            jumpSeq, 
            active, 
            System.nanoTime());
    }

    private static double trace(JsonObject json, int var1, double var2) throws IOException {
        if (!json.has("trace")) {
            return var2;
        } else {
            JsonArray asJsonArray = json.getAsJsonArray("trace");
            if (asJsonArray.size() != 3) {
                throw new IOException("Invalid tracer");
            } else {
                double asDouble = asJsonArray.get(var1).getAsDouble();
                if (Double.isFinite(asDouble) && !(Math.abs(asDouble) > 128.0)) {
                    return asDouble;
                } else {
                    throw new IOException("Invalid tracer");
                }
            }
        }
    }

    ChickenGunSession(String name, String host, int port) {
        this.input = new Input(0.0, 0.0, 0.0, 0.0, false, false, false, false, false, false, "ak", 0, 0, false, 0L);
        this.status = "Подключение к арене…";
        this.name = name;
        this.host = host;
        this.port = port;
        this.worker = Thread.ofVirtual().name("daamky-chickengun").start(this::run);
    }

    private static boolean flag(JsonObject json, String var1) {
        return json.has(var1) && json.get(var1).getAsBoolean();
    }

    private static double optional(JsonObject json, String var1, double var2) throws IOException {
        double var4 = json.has(var1) ? json.get(var1).getAsDouble() : var2;
        if (!Double.isFinite(var4)) {
            throw new IOException("Invalid actor value");
        } else {
            return var4;
        }
    }

    public Frames frames() {
        return this.frames;
    }

    @Override
    public void close() {
        this.closed = true;
        this.input = new Input(0.0, 0.0, 0.0, 0.0, false, false, false, false, false, false, "ak", 0, 0, false, 0L);
        this.worker.interrupt();
        Socket socket = this.socket;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException failure) {
            }
        }
        this.frames = null;
    }

    private void run() {
        while (!this.closed) {
            this.frames = null;
            try (Socket socket = new Socket()) {
                label249: {
                    this.socket = socket;
                    if (!this.closed) {
                        socket.connect(new InetSocketAddress(this.host, this.port), 5000);
                        socket.setTcpNoDelay(true);
                        socket.setSoTimeout(5000);
                        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                        BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                        JsonObject json = new JsonObject();
                        json.addProperty("type", "hello");
                        json.addProperty("key", "daamky_presence_26_2_v1");
                        json.addProperty("name", this.name);
                        write(bufferedWriter, json);
                        JsonObject asJsonObject = JsonParser.parseString(readLine(bufferedReader)).getAsJsonObject();
                        if (!"welcome".equals(asJsonObject.get("type").getAsString())) {
                            throw new IOException("No welcome");
                        }
                        ArrayList<String> list = new ArrayList();
                        for (JsonElement element : asJsonObject.getAsJsonArray("map")) {
                            String asString = element.getAsString();
                            if (asString.length() != 16 || !asString.matches("[012]+")) {
                                throw new IOException("Invalid map");
                            }
                            list.add(asString);
                        }
                        if (list.size() != 16) {
                            throw new IOException("Invalid map");
                        }
                        this.map = List.copyOf(list);
                        this.status = "На арене";
                        Thread thread = Thread.ofVirtual().name("daamky-chickengun-input").start(() -> {
                            while (true) {
                                try {
                                    if (!this.closed && !socket.isClosed()) {
                                        Input input = this.input;
                                        boolean var4x = System.nanoTime() - input.at < 250000000L;
                                        JsonObject json2 = new JsonObject();
                                        json2.addProperty("type", "input");
                                        json2.addProperty("f", var4x ? input.forward : 0.0);
                                        json2.addProperty("s", var4x ? input.strafe : 0.0);
                                        json2.addProperty("a", input.angle);
                                        json2.addProperty("p", input.pitch);
                                        json2.addProperty("fire", var4x && input.fire);
                                        json2.addProperty("reload", var4x && input.reload);
                                        json2.addProperty("jump", var4x && input.jump);
                                        json2.addProperty("crouch", var4x && input.crouch);
                                        json2.addProperty("sprint", var4x && input.sprint);
                                        json2.addProperty("aim", var4x && input.aim);
                                        json2.addProperty("active", var4x && input.active);
                                        json2.addProperty("weapon", input.weapon);
                                        json2.addProperty("fire_seq", input.fireSeq);
                                        json2.addProperty("jump_seq", input.jumpSeq);
                                        write(bufferedWriter, json2);
                                        Thread.sleep(50L);
                                        continue;
                                    }
                                } catch (Exception failure) {
                                    try {
                                        socket.close();
                                    } catch (IOException failure2) {
                                    }
                                }
                                return;
                            }
                        });
                        try {
                            while (true) {
                                if (this.closed) {
                                    break label249;
                                }
                                JsonObject asJsonObject2 = JsonParser.parseString(readLine(bufferedReader)).getAsJsonObject();
                                if ("state".equals(asJsonObject2.get("type").getAsString())) {
                                    Frame frame = parse(asJsonObject2);
                                    Frames frames = this.frames;
                                    this.frames = new Frames(frames == null ? frame : frames.current, frame);
                                }
                            }
                        } finally {
                            thread.interrupt();
                        }
                    }
                    return;
                }
            } catch (Exception failure3) {
                if (this.closed) {
                    return;
                }
                this.status = "Нет связи с ареной · повторное подключение…";
            } finally {
                this.socket = null;
            }
            if (!this.closed) {
                try {
                    Thread.sleep(2000L);
                } catch (InterruptedException failure4) {
                    return;
                }
            }
        }
    }

    static Frame parse(JsonObject json) throws IOException {
        ArrayList<Actor> actors = new ArrayList();
        for (JsonElement element : json.getAsJsonArray("players")) {
            if (actors.size() >= 16) {
                throw new IOException("Too many actors");
            }
            JsonObject asJsonObject = element.getAsJsonObject();
            double asDouble = asJsonObject.get("x").getAsDouble();
            double asDouble2 = asJsonObject.get("y").getAsDouble();
            double asDouble3 = asJsonObject.get("a").getAsDouble();
            if (!Double.isFinite(asDouble + asDouble2 + asDouble3) || 
                asDouble < 0.0 || 
                asDouble2 < 0.0 || 
                asDouble > 16.0 || 
                asDouble2 > 16.0) {
                throw new IOException("Invalid position");
            }
            String asString = asJsonObject.get("name").getAsString();
            if (asString.length() > 48) {
                throw new IOException("Invalid name");
            }
            actors.add(new Actor(
                asJsonObject.get("id")
                .getAsString(), 
                asString, 
                asJsonObject.get("bot")
                .getAsBoolean(), 
                asDouble, 
                asDouble2, 
                asDouble3, 
                asJsonObject.get("hp")
                .getAsInt(), 
                asJsonObject.get("ammo")
                .getAsInt(), 
                asJsonObject.get("k")
                .getAsInt(), 
                asJsonObject.get("d")
                .getAsInt(), 
                asJsonObject.get("shot")
                .getAsInt(), 
                asJsonObject.get("hit")
                .getAsInt(), 
                asJsonObject.get("hurt")
                .getAsInt(), 
                asJsonObject.get("reload")
                .getAsFloat(), 
                asJsonObject.get("respawn")
                .getAsFloat(), 
                Math.clamp(optional(asJsonObject, "z", 0.0), 0.0, 2.0), 
                flag(asJsonObject, "crouch"), 
                flag(asJsonObject, "sprint"), 
                flag(asJsonObject, "aim"), 
                asJsonObject.has("weapon") ? asJsonObject.get("weapon")
                .getAsString() : "ak", 
                (int) optional(asJsonObject, "mag", 30.0), 
                (float) optional(asJsonObject, "reload_time", 1.4), 
                (int) optional(asJsonObject, "headshots", 0.0), 
                (int) optional(asJsonObject, "damage", 0.0), 
                (float) optional(asJsonObject, "shield", 0.0), 
                trace(asJsonObject, 0, asDouble), 
                trace(asJsonObject, 1, 0.84), 
                trace(asJsonObject, 2, asDouble2)));
        }
        ArrayList<String> list = new ArrayList();
        for (JsonElement element2 : json.getAsJsonArray("events")) {
            if (list.size() == 4) {
                list.removeFirst();
            }
            JsonObject asJsonObject2 = element2.getAsJsonObject();
            list.add(asJsonObject2.get("killer")
                .getAsString() + "  [" + (asJsonObject2.has("weapon") ? WeaponType.byId(asJsonObject2.get("weapon")
                .getAsString())
                .label() : "AK-47") + "]  " + asJsonObject2.get("victim")
                .getAsString() + (flag(asJsonObject2, "headshot") ? "  HS" : ""));
        }
        return new Frame(
            json.get("you")
            .getAsString(), 
            json.get("humans")
            .getAsInt(), 
            List.copyOf(actors), 
            List.copyOf(list), 
            System.nanoTime());
    }

    public String status() {
        return this.status;
    }

    private static String readLine(Reader reader) throws IOException {
        StringBuilder textBuilder = new StringBuilder();
        int var2;
        while ((var2 = reader.read()) != -1) {
            if (var2 == 10) {
                return textBuilder.toString();
            }
            if (textBuilder.length() >= 16384) {
                throw new IOException("Oversized state");
            }
            textBuilder.append((char) var2);
        }
        throw new EOFException();
    }

    public void input(double forward, double strafe, double angle, double pitch, boolean fire, boolean reload) {
        this.input(forward, strafe, angle, pitch, fire, reload, false, false, false, false, WeaponType.AK, 0, 0, true);
    }

    public void input(double forward, double strafe, double angle, boolean fire, boolean reload) {
        this.input(forward, strafe, angle, 0.0, fire, reload);
    }

    private static void write(BufferedWriter bufferedWriter, JsonObject json) throws IOException {
        bufferedWriter.write(json.toString());
        bufferedWriter.newLine();
        bufferedWriter.flush();
    }

    public record Actor(String id, String name, boolean bot, double x, double y, double angle, int hp, int ammo, int kills, int deaths, int shot, int hit, int hurt, float reload, float respawn, double elevation, boolean crouch, boolean sprint, boolean aiming, String weapon, int magazine, float reloadTime, int headshots, int damage, float shield, double traceX, double traceY, double traceZ) {

        public double bodyScale() {
            return this.crouch ? 0.68 : 1.0;
        }

        public double eyeHeight() {
            return this.elevation + (this.crouch ? 0.57 : 0.84);
        }

        public WeaponType loadout() {
            return WeaponType.byId(this.weapon);
        }
    }

    public record Frame(String you, int humans, List<Actor> players, List<String> events, long received) {

        public Actor self() {
            return this.players.stream().filter(actor -> actor.id.equals(this.you)).findFirst().orElse(null);
        }
    }

    public record Frames(Frame previous, Frame current) {
    }

    record Input(double forward, double strafe, double angle, double pitch, boolean fire, boolean reload, boolean jump, boolean crouch, boolean sprint, boolean aim, String weapon, int fireSeq, int jumpSeq, boolean active, long at) {
    }
}
