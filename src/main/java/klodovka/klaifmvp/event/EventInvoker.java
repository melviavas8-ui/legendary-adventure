package klodovka.klaifmvp.event;

@FunctionalInterface
public interface EventInvoker {

    void invoke(Object var1, Event event);
}
