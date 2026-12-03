package klodovka.klaifmvp.util;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProtocolVersion {

    public static final int V1_21_11 = 774;

    public static final int V1_21 = 767;

    public static final int V1_17_1 = 756;

    private static final Logger LOGGER = LoggerFactory.getLogger(ProtocolVersion.class);

    private static boolean warned;

    public static final int V1_16_5 = 754;

    private ProtocolVersion() {
    }

    // $VF: Removed empty exception range
    public static Version currentVersion() {
        if (!isViaFabricPlusLoaded()) {
            WorldVersion currentVersion = SharedConstants.getCurrentVersion();
            return new Version(currentVersion.protocolVersion(), currentVersion.name());
        } else {
            try {
                Bridge bridge = Holder.BRIDGE;
                if (bridge == null) {
                    return null;
                } else {
                    Minecraft client = Minecraft.getInstance();
                    ClientPacketListener clientPacketListener = client == null ? null : client.getConnection();
                    return bridge.read(clientPacketListener == null ? null : clientPacketListener.getConnection());
                }
            } catch (LinkageError | RuntimeException | ReflectiveOperationException failure) {
                warn(failure);
                return null;
            }
        }
    }

    public static boolean isViaFabricPlusLoaded() {
        return FabricLoader.getInstance().isModLoaded("viafabricplus");
    }

    private static void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            LOGGER.warn("Could not read the installed ViaFabricPlus target protocol", failure);
        }
    }

    static final class Bridge {

        private final Method id;

        private final Method translation;

        private final Method api;

        private final Method name;

        private final Method connectionVersion;

        private final Method selectedVersion;

        private final Method type;

        private final Method known;

        private Version read(Connection connection) throws ReflectiveOperationException {
            Object var2 = this.translation.invoke(this.api.invoke(null));
            Object var3 = connection == null ? this.selectedVersion.invoke(var2) : this.connectionVersion.invoke(var2, connection);
            return var3 != null && 
                Boolean.TRUE.equals(this.known.invoke(var3)) && 
                "RELEASE".equals(((Enum) this.type.invoke(var3)).name()) ? new Version(((Number) this.id.invoke(var3)).intValue(), (String) this.name.invoke(var3)) : null;
        }

        private Bridge(ClassLoader classLoader) throws ReflectiveOperationException {
            Class type = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus", false, classLoader);
            Class type2 = Class.forName("com.viaversion.viafabricplus.api.ViaFabricPlusAPI", false, classLoader);
            Class type3 = Class.forName("com.viaversion.viafabricplus.api.protocoltranslator.ProtocolTranslation", false, classLoader);
            Class type4 = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion", false, classLoader);
            this.api = type.getMethod("api");
            this.translation = type2.getMethod("protocolTranslation");
            this.connectionVersion = type3.getMethod("targetVersion", Connection.class);
            this.selectedVersion = type3.getMethod("targetVersion");
            this.id = type4.getMethod("getVersion");
            this.name = type4.getMethod("getName");
            this.known = type4.getMethod("isKnown");
            this.type = type4.getMethod("getVersionType");
        }
    }

    static final class Holder {

        private static final Bridge BRIDGE = create();

        private Holder() {
        }

        // $VF: Removed empty exception range
        private static Bridge create() {
            try {
                return new Bridge(ProtocolVersion.class.getClassLoader());
            } catch (LinkageError | RuntimeException | ReflectiveOperationException failure) {
                ProtocolVersion.warn(failure);
                return null;
            }
        }
    }

    public record Version(int protocol, String name) {

        public boolean legacyFlight() {
            return this.protocol == 754 || this.protocol == 756;
        }

        public boolean modernFlight() {
            return this.protocol >= 767;
        }
    }
}
