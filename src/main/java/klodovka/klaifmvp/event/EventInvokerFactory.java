package klodovka.klaifmvp.event;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class EventInvokerFactory {

    private static final Lookup ROOT_LOOKUP = MethodHandles.lookup();

    private static final MethodType INVOKER_TYPE = MethodType.methodType(void.class, Object.class, Event.class);

    private EventInvokerFactory() {
    }

    // $VF: Removed empty exception range
    public static EventInvoker compile(Method method) {
        try {
            MethodHandle methodHandle = MethodHandles.privateLookupIn(method.getDeclaringClass(), ROOT_LOOKUP).unreflect(method);
            if (Modifier.isStatic(method.getModifiers())) {
                methodHandle = MethodHandles.dropArguments(methodHandle, 0, Object.class);
            }
            MethodHandle methodHandle2 = methodHandle.asType(INVOKER_TYPE);
            return (var1x, event) -> {
                try {
                    methodHandle2.invokeExact((Object) var1x, (Event) event);
                } catch (Throwable failure) {
                    throw new EventInvocationException(failure);
                }
            };
        } catch (Throwable failure2) {
            throw new IllegalStateException("Failed to compile event invoker for " + method, failure2);
        }
    }

    static final class EventInvocationException extends RuntimeException {

        private EventInvocationException(Throwable failure) {
            super(failure);
        }
    }
}
