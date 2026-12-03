package klodovka.klaifmvp.event;

final class EventRegistry {

    private volatile ListenerSnapshot snapshot = ListenerSnapshot.EMPTY;

    private static ListenerSnapshot createSnapshot(EventListenerMetadata[] eventListenerMetadatas) {
        int var1 = eventListenerMetadatas.length;
        Object[] values = new Object[var1];
        EventInvoker[] eventInvokers = new EventInvoker[var1];
        for (int index = 0; index < var1; index++) {
            EventListenerMetadata eventListenerMetadata = eventListenerMetadatas[index];
            values[index] = eventListenerMetadata.owner;
            eventInvokers[index] = eventListenerMetadata.invoker;
        }
        return new ListenerSnapshot(eventListenerMetadatas, values, eventInvokers);
    }

    boolean hasListeners() {
        return this.snapshot.metadata.length != 0;
    }

    synchronized void remove(EventListenerMetadata eventListenerMetadata) {
        EventListenerMetadata[] eventListenerMetadatas = this.snapshot.metadata;
        int var3 = -1;
        for (int index = 0; index < eventListenerMetadatas.length; index++) {
            if (eventListenerMetadatas[index] == eventListenerMetadata) {
                var3 = index;
                break;
            }
        }
        if (var3 != -1) {
            if (eventListenerMetadatas.length == 1) {
                this.snapshot = ListenerSnapshot.EMPTY;
            } else {
                EventListenerMetadata[] eventListenerMetadatas2 = new EventListenerMetadata[eventListenerMetadatas.length - 1];
                System.arraycopy(eventListenerMetadatas, 0, eventListenerMetadatas2, 0, var3);
                System.arraycopy(eventListenerMetadatas, var3 + 1, eventListenerMetadatas2, var3, eventListenerMetadatas.length - var3 - 1);
                this.snapshot = createSnapshot(eventListenerMetadatas2);
            }
        }
    }

    synchronized void add(EventListenerMetadata eventListenerMetadata) {
        EventListenerMetadata[] eventListenerMetadatas = this.snapshot.metadata;
        int index = eventListenerMetadatas.length;
        for (int index2 = 0; index2 < eventListenerMetadatas.length; index2++) {
            if (eventListenerMetadata.priority > eventListenerMetadatas[index2].priority) {
                index = index2;
                break;
            }
        }
        EventListenerMetadata[] eventListenerMetadatas2 = new EventListenerMetadata[eventListenerMetadatas.length + 1];
        System.arraycopy(eventListenerMetadatas, 0, eventListenerMetadatas2, 0, index);
        eventListenerMetadatas2[index] = eventListenerMetadata;
        System.arraycopy(eventListenerMetadatas, index, eventListenerMetadatas2, index + 1, eventListenerMetadatas.length - index);
        this.snapshot = createSnapshot(eventListenerMetadatas2);
    }

    ListenerSnapshot snapshot() {
        return this.snapshot;
    }

    synchronized void clear() {
        this.snapshot = ListenerSnapshot.EMPTY;
    }
}
