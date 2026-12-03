package klodovka.klaifmvp.event;

final class EventListenerMetadata {

    final String methodName;

    final Object owner;

    volatile boolean linkageFailed;

    final int priority;

    final EventInvoker invoker;

    EventListenerMetadata(Object owner, EventInvoker invoker, int priority, String methodName) {
        this.owner = owner;
        this.invoker = invoker;
        this.priority = priority;
        this.methodName = methodName;
    }
}
