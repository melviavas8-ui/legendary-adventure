package klodovka.klaifmvp.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

public final class TextureRegistry {

    private static final List<Identifier> ALL = new ArrayList<>();

    public static final Identifier TARGET = texture("target.png");

    private TextureRegistry() {
    }

    private static Identifier register(Identifier identifier) {
        synchronized (ALL) {
            ALL.add(identifier);
            return identifier;
        }
    }

    // $VF: Removed empty exception range
    public static List<Identifier> all() {
        touch(Logos.BOOT, Hud.ARROW_OUTLINE, Shader.BLOOM, Shader.GHOST_GLOW, Header.SEARCH, Icons.BOXES);
        synchronized (ALL) {
            return List.copyOf(ALL);
        }
    }

    private static void touch(Identifier... identifiers) {
    }

    private static Identifier svg(String var0) {
        return texture("menu/" + var0 + ".svg");
    }

    private static Identifier texture(String var0) {
        return register(Identifier.parse("daamky:textures/" + var0));
    }

    public static final class Header {

        public static final Identifier SEARCH = TextureRegistry.svg("header/search");

        public static final Identifier CHEVRON_LEFT = TextureRegistry.svg("header/chevron_left");

        public static final Identifier CHEVRON_RIGHT = TextureRegistry.svg("header/chevron_right");

        public static final Identifier SETTINGS = TextureRegistry.svg("header/settings");

        public static final Identifier FRIENDS = TextureRegistry.svg("header/friends");

        public static final Identifier PROFILE_ADD = TextureRegistry.svg("header/profile_add");

        public static final Identifier DOCUMENT = TextureRegistry.svg("header/document");

        public static final Identifier DEV_AVATAR = TextureRegistry.texture("menu/header/dev.png");

        private Header() {
        }
    }

    public static final class Hud {

        public static final Identifier ARROW_OUTLINE = TextureRegistry.texture("hud/arrow.png");

        public static final Identifier ARROW_FILLED = TextureRegistry.texture("hud/filled_arrow.png");

        private Hud() {
        }
    }

    public static final class Icons {

        public static final Identifier BOXES = TextureRegistry.svg("icons/boxes");

        public static final Identifier BRAIN = TextureRegistry.svg("icons/brain");

        public static final Identifier CHEVRON_DOWN = TextureRegistry.svg("icons/chevron_down");

        public static final Identifier CHEVRONS_LEFT_RIGHT = TextureRegistry.svg("icons/chevrons_left_right");

        public static final Identifier CHEVRONS_LEFT_RIGHT_ELLIPSIS = TextureRegistry.svg("icons/chevrons_left_right_ellipsis");

        public static final Identifier CIRCLE_PLUS = TextureRegistry.svg("icons/circle_plus");

        public static final Identifier COMMAND = TextureRegistry.svg("icons/command");

        public static final Identifier DELETE = TextureRegistry.svg("icons/delete");

        public static final Identifier DELETE_LEFT = TextureRegistry.svg("icons/delete_left");

        public static final Identifier DICES = TextureRegistry.svg("icons/dices");

        public static final Identifier EYE = TextureRegistry.svg("icons/eye");

        public static final Identifier GAMEPAD = TextureRegistry.svg("icons/gamepad_2");

        public static final Identifier GIFT = TextureRegistry.svg("icons/gift");

        public static final Identifier HARD_DRIVE = TextureRegistry.svg("icons/hard_drive");

        public static final Identifier KEYBOARD = TextureRegistry.svg("icons/keyboard");

        public static final Identifier MOVE_3D = TextureRegistry.svg("icons/move_3d");

        public static final Identifier OPTION = TextureRegistry.svg("icons/option");

        public static final Identifier PERSON_STANDING = TextureRegistry.svg("icons/person_standing");

        public static final Identifier PIN = TextureRegistry.svg("icons/pin");

        public static final Identifier PLUS = TextureRegistry.svg("icons/plus");

        public static final Identifier REFRESH_CCW = TextureRegistry.svg("icons/refresh_ccw");

        public static final Identifier SCAN_HEART = TextureRegistry.svg("icons/scan_heart");

        public static final Identifier SPARKLES = TextureRegistry.svg("icons/sparkles");

        public static final Identifier SWORDS = TextureRegistry.svg("icons/swords");

        public static final Identifier TRIANGLE_ALERT = TextureRegistry.svg("icons/triangle_alert");

        public static final Identifier USER_ROUND = TextureRegistry.svg("icons/user_round");

        public static final Identifier USER_ROUND_PLUS = TextureRegistry.svg("icons/user_round_plus");

        private Icons() {
        }
    }

    public static final class Logos {

        public static final Identifier BOOT = TextureRegistry.texture("menu/logo_boot.svg");

        public static final Identifier BOLT = TextureRegistry.texture("hud/logo_bolt.svg");

        private Logos() {
        }
    }

    public static final class Shader {

        public static final Identifier BLOOM = TextureRegistry.texture("shader/bloom.png");

        public static final Identifier GHOST_GLOW = TextureRegistry.texture("shader/ghost_glow.png");

        public static final Identifier JUMP_FREQUENCY = TextureRegistry.texture("shader/jump_frequency.png");

        private Shader() {
        }
    }
}
