package klodovka.klaifmvp.optimization;

import java.util.Locale;
import org.lwjgl.opengl.GL11C;
import org.slf4j.LoggerFactory;

public final class GlStateShortcuts {

    private static volatile boolean stateShortcuts;

    private GlStateShortcuts() {
    }

    public static boolean allowsStateShortcuts() {
        return stateShortcuts;
    }

    static void configure(String var0, String var1, boolean var2) {
        String var3 = var1 == null ? "" : var1.toLowerCase(Locale.ROOT);
        boolean var4 = var0 != null && 
            var0.toLowerCase(Locale.ROOT)
            .contains("intel") && 
            (var3.contains("uhd") || 
            var3.contains("hd graphics") || 
            var3.contains("iris") || 
            var3.contains("xe graphics"));
        stateShortcuts = var0 != null && var1 != null && (!var2 || !var4);
    }

    public static void initializeContext() {
        configure(GL11C.glGetString(7936), GL11C.glGetString(7937), System.getProperty("os.name", "")
            .toLowerCase(Locale.ROOT)
            .startsWith("windows"));
        if (!stateShortcuts) {
            LoggerFactory.getLogger("DaamkyOpenGL").info("Using standard framebuffer and texture-buffer updates for OpenGL compatibility");
        }
    }
}
