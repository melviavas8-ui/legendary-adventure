package klodovka.klaifmvp.event;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.diagnostic.CrashDiagnostics;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.util.UnhookState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.throwables.MixinError;
import org.spongepowered.asm.mixin.throwables.MixinException;

public class EventBus {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventBus.class);

    private static final ListenerRegistration[] EMPTY_REGISTRATIONS = new ListenerRegistration[0];

    private static final Object OWNER_REGISTRATIONS_LOCK = new Object();

    private static final ClassValue<ListenerDefinition[]> DEFINITION_CACHE = new ClassValue<ListenerDefinition[]>() {

        protected ListenerDefinition[] computeValue(Class<?> type) {
            return EventBus.scanDefinitions(type);
        }
    };

    private static final ConcurrentHashMap<Class<? extends Event>, EventRegistry> REGISTRIES = new ConcurrentHashMap<>();

    private static final IdentityHashMap<Object, ListenerRegistration[]> OWNER_REGISTRATIONS = new IdentityHashMap<>();

    private static void dispatchCancellable(ListenerSnapshot listenerSnapshot, Event event, CancellableEvent event2) {
        EventInvoker[] eventInvokers = listenerSnapshot.invokers;
        Object[] values = listenerSnapshot.owners;
        EventListenerMetadata[] eventListenerMetadatas = listenerSnapshot.metadata;
        for (int index = 0; index < eventInvokers.length; index++) {
            invokeListener(eventInvokers[index], values[index], eventListenerMetadatas[index], event);
            if (event2.isCancelled()) {
                return;
            }
        }
    }

    private static boolean canOverride(Method method) {
        int modifiers = method.getModifiers();
        return !Modifier.isPrivate(modifiers) && !Modifier.isStatic(modifiers);
    }

    private static ListenerDefinition[] scanDefinitions(Class<?> type) {
        ArrayList<ListenerDefinition> listenerDefinitions = new ArrayList<>(4);
        HashSet<String> set = new HashSet();
        for (Class type2 = type; type2 != null && type2 != Object.class; type2 = type2.getSuperclass()) {
            Method[] declaredMethods = type2.getDeclaredMethods();
            for (Method method : declaredMethods) {
                if (!method.isSynthetic() && !method.isBridge()) {
                    String var9 = methodSignature(method);
                    Subscribe annotation = method.getAnnotation(Subscribe.class);
                    boolean var11 = set.contains(var9);
                    if (!var11 && annotation != null) {
                        Class type3 = resolveEventType(type, method);
                        listenerDefinitions.add(new ListenerDefinition(type3, annotation.priority(), method.getName(), EventInvokerFactory.compile(method)));
                    }
                    if (canOverride(method)) {
                        set.add(var9);
                    }
                }
            }
        }
        return listenerDefinitions.toArray(ListenerDefinition[]::new);
    }

    private static void invokeListener(EventInvoker eventInvoker, Object var1, EventListenerMetadata eventListenerMetadata, Event event) {
        if (!UnhookState.isActive() || 
            var1 instanceof InventoryActionManager || 
            event instanceof ShutdownEvent || 
            event instanceof WorldLeaveEvent) {
            if (!eventListenerMetadata.linkageFailed) {
                try {
                    eventInvoker.invoke(var1, event);
                } catch (Throwable failure) {
                    Throwable failure2 = failure;
                    Throwable failure3 = failure;
                    for (int index = 0; failure3 != null && index < 16; index++) {
                        if (failure3 instanceof LinkageError || failure3 instanceof MixinError || failure3 instanceof MixinException) {
                            eventListenerMetadata.linkageFailed = true;
                            break;
                        }
                        Throwable cause = failure3.getCause();
                        if (cause == failure3) {
                            break;
                        }
                        failure3 = cause;
                    }
                    try {
                        CrashDiagnostics.recordError(failure2, "Event " + event.getClass()
                            .getName() + " -> " + var1.getClass()
                            .getName() + "::" + eventListenerMetadata.methodName);
                    } catch (Throwable failure4) {
                    }
                    LOGGER.error("Failed to dispatch {} to {}::{} (listener disabled: {})", new Object[] { event.getClass()
                        .getSimpleName(), var1.getClass()
                        .getName(), eventListenerMetadata.methodName, eventListenerMetadata.linkageFailed, failure });
                }
            }
        }
    }

    private static Class<? extends Event> resolveEventType(Class<?> type, Method method) {
        if (Modifier.isAbstract(method.getModifiers())) {
            throw new IllegalArgumentException("Annotated listener method " + type.getName() + "::" + method.getName() + " cannot be abstract.");
        } else if (method.getReturnType() != void.class) {
            throw new IllegalArgumentException("Annotated listener method " + type.getName() + "::" + method.getName() + " must return void.");
        } else if (method.getParameterCount() != 1) {
            throw new IllegalArgumentException("Annotated listener method " + type.getName() + "::" + method.getName() + " must have exactly one event parameter.");
        } else {
            Class type2 = method.getParameterTypes()[0];
            if (!Event.class.isAssignableFrom(type2)) {
                throw new IllegalArgumentException("Annotated listener method " + type.getName() + "::" + method.getName() + " parameter must extend " + Event.class.getName() + ".");
            } else {
                return type2;
            }
        }
    }

    public static boolean hasListeners(Class<? extends Event> type) {
        EventRegistry eventRegistry = REGISTRIES.get(type);
        return eventRegistry != null && eventRegistry.hasListeners();
    }

    public static <T extends Event> T call(T event2) {
        if (event2 == null) {
            return null;
        } else {
            event2.reset();
            if (BotManager.INSTANCE.suppressEvents()) {
                return (T) event2;
            } else if (ResourceTransition.INSTANCE.isTransitioning() && event2 instanceof Render3DEvent) {
                event2.complete();
                return (T) event2;
            } else {
                EventRegistry eventRegistry = REGISTRIES.get(event2.getClass());
                if (eventRegistry != null) {
                    ListenerSnapshot listenerSnapshot = eventRegistry.snapshot();
                    if (event2 instanceof CancellableEvent event) {
                        dispatchCancellable(listenerSnapshot, event2, event);
                    } else {
                        dispatchNonCancellable(listenerSnapshot, event2);
                    }
                }
                event2.complete();
                return (T) event2;
            }
        }
    }

    public static void unsubscribe(Object var0) {
        if (var0 != null) {
            ListenerRegistration[] listenerRegistrations;
            synchronized (OWNER_REGISTRATIONS_LOCK) {
                listenerRegistrations = OWNER_REGISTRATIONS.remove(var0);
            }
            if (listenerRegistrations != null) {
                for (ListenerRegistration listenerRegistration : listenerRegistrations) {
                    EventRegistry eventRegistry = REGISTRIES.get(listenerRegistration.eventType());
                    if (eventRegistry != null) {
                        eventRegistry.remove(listenerRegistration.listener());
                    }
                }
            }
        }
    }

    public static void subscribe(Object owner) {
        if (owner != null) {
            ListenerDefinition[] listenerDefinitions = DEFINITION_CACHE.get(owner.getClass());
            synchronized (OWNER_REGISTRATIONS_LOCK) {
                if (!OWNER_REGISTRATIONS.containsKey(owner)) {
                    if (listenerDefinitions.length == 0) {
                        OWNER_REGISTRATIONS.put(owner, EMPTY_REGISTRATIONS);
                    } else {
                        ListenerRegistration[] listenerRegistrations = new ListenerRegistration[listenerDefinitions.length];
                        for (int index = 0; index < listenerDefinitions.length; index++) {
                            ListenerDefinition listenerDefinition = listenerDefinitions[index];
                            EventListenerMetadata eventListenerMetadata = new EventListenerMetadata(owner, listenerDefinition.invoker(), listenerDefinition.priority(), listenerDefinition.methodName());
                            REGISTRIES.computeIfAbsent(listenerDefinition.eventType(), type -> new EventRegistry())
                                .add(eventListenerMetadata);
                            listenerRegistrations[index] = new ListenerRegistration(listenerDefinition.eventType(), eventListenerMetadata);
                        }
                        OWNER_REGISTRATIONS.put(owner, listenerRegistrations);
                    }
                }
            }
        }
    }

    public static <T extends Event> T callEvent(T event2) {
        return call((T) event2);
    }

    private static void dispatchNonCancellable(ListenerSnapshot listenerSnapshot, Event event) {
        EventInvoker[] eventInvokers = listenerSnapshot.invokers;
        Object[] values = listenerSnapshot.owners;
        EventListenerMetadata[] eventListenerMetadatas = listenerSnapshot.metadata;
        for (int index = 0; index < eventInvokers.length; index++) {
            invokeListener(eventInvokers[index], values[index], eventListenerMetadatas[index], event);
        }
    }

    private static String methodSignature(Method method) {
        StringBuilder textBuilder = new StringBuilder(64);
        textBuilder.append(method.getName()).append('(');
        Class[] parameterTypes = method.getParameterTypes();
        for (int index = 0; index < parameterTypes.length; index++) {
            if (index > 0) {
                textBuilder.append(',');
            }
            textBuilder.append(parameterTypes[index].getName());
        }
        return textBuilder.append(")->").append(method.getReturnType().getName()).toString();
    }

    public static void unregisterAll() {
        synchronized (OWNER_REGISTRATIONS_LOCK) {
            OWNER_REGISTRATIONS.clear();
        }
        for (EventRegistry eventRegistry : REGISTRIES.values()) {
            eventRegistry.clear();
        }
    }
}
