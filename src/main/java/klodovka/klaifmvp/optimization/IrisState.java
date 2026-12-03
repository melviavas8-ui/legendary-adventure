package klodovka.klaifmvp.optimization;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

final class IrisState {

    private static boolean active;

    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private static boolean initialized;

    private static Method inUse;

    private static Object api;

    static boolean active() {
        return IRIS && (!initialized || active);
    }

    static void refresh() {
        if (IRIS) {
            if (!initialized) {
                initialized = true;
                try {
                    Class type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    api = type.getMethod("getInstance").invoke(null);
                    inUse = type.getMethod("isShaderPackInUse");
                } catch (ReflectiveOperationException failure) {
                    active = true;
                }
            }
            if (inUse != null) {
                try {
                    active = (Boolean) inUse.invoke(api);
                } catch (ReflectiveOperationException failure2) {
                    active = true;
                }
            }
        }
    }
}
