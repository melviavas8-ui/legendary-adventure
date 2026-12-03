package klodovka.klaifmvp.event;

final class ListenerSnapshot {

    static final ListenerSnapshot EMPTY = new ListenerSnapshot(new EventListenerMetadata[0], new Object[0], new EventInvoker[0]);

    final Object[] owners;

    final EventInvoker[] invokers;

    final EventListenerMetadata[] metadata;

    ListenerSnapshot(EventListenerMetadata[] metadata, Object[] owners, EventInvoker[] invokers) {
        this.metadata = metadata;
        this.owners = owners;
        this.invokers = invokers;
    }
}
