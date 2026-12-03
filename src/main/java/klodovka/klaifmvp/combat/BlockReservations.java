package klodovka.klaifmvp.combat;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.BlockPos;

public final class BlockReservations implements MinecraftAccess {

    private static final Long2IntOpenHashMap EXPIRATION = new Long2IntOpenHashMap();

    private static final Long2ObjectOpenHashMap<Object> OWNERS = new Long2ObjectOpenHashMap();

    public static void release(Object var0) {
        OWNERS.long2ObjectEntrySet().removeIf(entry -> {
            if (entry.getValue() != var0) {
                return false;
            } else {
                EXPIRATION.remove(entry.getLongKey());
                return true;
            }
        });
    }

    public static void cleanExpired() {
        if (mc.player == null) {
            EXPIRATION.clear();
            OWNERS.clear();
        } else {
            int var0 = mc.player.tickCount;
            EXPIRATION.long2IntEntrySet().removeIf(entry -> {
                if (var0 > entry.getIntValue()) {
                    OWNERS.remove(entry.getLongKey());
                    return true;
                } else {
                    return false;
                }
            });
        }
    }

    static {
        EXPIRATION.defaultReturnValue(Integer.MIN_VALUE);
    }

    public static boolean isReservedByOther(Object var0, BlockPos pos) {
        if (pos != null && mc.player != null) {
            long var2 = pos.asLong();
            int var4 = EXPIRATION.get(var2);
            if (var4 == Integer.MIN_VALUE) {
                return false;
            } else if (mc.player.tickCount > var4) {
                EXPIRATION.remove(var2);
                OWNERS.remove(var2);
                return false;
            } else {
                return OWNERS.get(var2) != var0;
            }
        } else {
            return false;
        }
    }

    private BlockReservations() {
    }

    public static void reserve(Object var0, BlockPos pos) {
        if (pos != null && mc.player != null) {
            if (EXPIRATION.size() > 64) {
                cleanExpired();
            }
            long var2 = pos.asLong();
            EXPIRATION.put(var2, mc.player.tickCount + 4);
            OWNERS.put(var2, var0);
        }
    }
}
