package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

public final class ModelSubmitCache {

    public static final double DISTANCE = 6.0;

    private static final Map<Object, Recording> CACHE = new IdentityHashMap<>();

    private static long cachedTick = Long.MIN_VALUE;

    private static final PoseStack SCRATCH = new PoseStack();

    private ModelSubmitCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void submit(
        Object var0, 
        long cachedTick2, 
        Vec3 vector, 
        SubmitNodeCollector submitNodeCollector, 
        Consumer<SubmitNodeCollector> consumer) {
        if (cachedTick2 != cachedTick) {
            CACHE.clear();
            cachedTick = cachedTick2;
        }
        Recording recording = CACHE.get(var0);
        if (recording == null) {
            recording = new Recording(vector);
            CACHE.put(var0, recording);
            consumer.accept((SubmitNodeCollector) recorder(SubmitNodeCollector.class, submitNodeCollector, recording, null, -1));
        } else if (!recording.replayable) {
            consumer.accept(submitNodeCollector);
        } else {
            replay(recording, vector, submitNodeCollector);
        }
    }

    private static Object recorder(Class<?> type, Object var1, Recording recording, Method method, int var4) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class[] { type }, (var4x, method2, values) -> {
            if (method2.getDeclaringClass() == Object.class) {
                return method2.getName().equals("equals") ? var4x == values[0] : method2.invoke(var1, values);
            } else {
                Object var7 = invoke(method2, var1, values);
                if (method2.getReturnType() == OrderedSubmitNodeCollector.class && method == null) {
                    return recorder(OrderedSubmitNodeCollector.class, var7, recording, method2, (Integer) values[0]);
                } else {
                    if (method2.getReturnType() == void.class) {
                        record(recording, method, var4, method2, values);
                    } else {
                        recording.replayable = false;
                    }
                    return var7;
                }
            }
        });
    }

    // $VF: Removed empty exception range
    private static Object invoke(Method method, Object var1, Object[] values) {
        try {
            return method.invoke(var1, values);
        } catch (InvocationTargetException failure) {
            throw failure.getCause() instanceof RuntimeException failure2 ? failure2 : new RuntimeException(failure.getCause());
        } catch (IllegalAccessException failure3) {
            throw new RuntimeException(failure3);
        }
    }

    private static void replay(Recording recording, Vec3 vector, SubmitNodeCollector submitNodeCollector) {
        float var3 = (float) (recording.x - vector.x);
        float var4 = (float) (recording.y - vector.y);
        float var5 = (float) (recording.z - vector.z);
        for (Call call : recording.calls) {
            if (call.pose != null) {
                SCRATCH.last().set(call.pose);
                SCRATCH.last().pose().translateLocal(var3, var4, var5);
            }
            Object var8 = call.order == null ? submitNodeCollector : invoke(call.order, submitNodeCollector, call.orderArgs);
            invoke(call.method, var8, call.args);
        }
    }

    public static void clear() {
        CACHE.clear();
        cachedTick = Long.MIN_VALUE;
    }

    private static void record(Recording recording, Method method, int var2, Method method2, Object[] values) {
        Object[] values2 = values == null ? null : (Object[]) values.clone();
        Pose pose = null;
        for (int index = 0; values2 != null && index < values2.length; index++) {
            if (values2[index] instanceof PoseStack pose2) {
                if (pose != null) {
                    recording.replayable = false;
                }
                pose = pose2.last().copy();
                values2[index] = SCRATCH;
            }
        }
        recording.calls.add(new Call(method, method == null ? null : new Object[] { var2 }, method2, values2, pose));
    }

    record Call(Method order, Object[] orderArgs, Method method, Object[] args, Pose pose) {
    }

    static final class Recording {

        final List<Call> calls = new ArrayList<>();

        final double y;

        final double z;

        boolean replayable = true;

        final double x;

        Recording(Vec3 vector) {
            this.x = vector.x;
            this.y = vector.y;
            this.z = vector.z;
        }
    }
}
