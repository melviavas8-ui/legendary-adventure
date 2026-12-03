package klodovka.klaifmvp.automation.mining;

public final class MiningResume {

    public static State next(State state, Signal signal, boolean var2) {
        if (signal == Signal.STOP) {
            return State.IDLE;
        } else if (signal == Signal.FAIL) {
            return State.ERROR;
        } else if (signal == Signal.CLUSTER_FOUND && state != State.IDLE && state != State.ERROR) {
            return State.FOUND;
        } else if (signal == Signal.UNSAFE && state != State.IDLE && state != State.FOUND && state != State.ERROR) {
            return State.PAUSED;
        } else {
            return switch(state) {
                case PAUSED ->
                    signal == Signal.START ? (var2 ? State.SERVER_TRANSFER : State.DESCENDING) : state;
                case FOUND ->
                    signal == Signal.TRANSFER_DONE ? State.DESCENDING : state;
                case DESCENDING ->
                    signal == Signal.DESCENT_DONE ? State.SEARCHING : (signal == Signal.PATH_STUCK ? State.BYPASSING : state);
                case SEARCHING ->
                    signal == Signal.PATH_STUCK ? State.BYPASSING : state;
                case IDLE ->
                    signal == Signal.BYPASS_DONE ? State.SEARCHING : state;
                case SERVER_TRANSFER, BYPASSING, ERROR ->
                    state;
            };
        }
    }

    public static State resume(State state, boolean var1) {
        if (state != null && state != State.IDLE && state != State.PAUSED && state != State.ERROR && state != State.FOUND) {
            return state;
        } else {
            return var1 ? State.SERVER_TRANSFER : State.DESCENDING;
        }
    }

    private MiningResume() {
    }

    public static enum Signal {

        START,
        TRANSFER_DONE,
        DESCENT_DONE,
        PATH_STUCK,
        BYPASS_DONE,
        CLUSTER_FOUND,
        UNSAFE,
        FAIL,
        STOP
    }

    public static enum State {

        IDLE,
        SERVER_TRANSFER,
        DESCENDING,
        SEARCHING,
        BYPASSING,
        FOUND,
        PAUSED,
        ERROR
    }
}
