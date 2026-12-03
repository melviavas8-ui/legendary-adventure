package klodovka.klaifmvp.event;

record ListenerRegistration(Class<? extends Event> eventType, EventListenerMetadata listener) {
}
