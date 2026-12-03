package klodovka.klaifmvp.account.auth;

public final class AuthenticationException extends RuntimeException {

    public AuthenticationException(String var1, Throwable failure) {
        super(var1, failure);
    }

    public AuthenticationException(String var1) {
        super(var1);
    }
}
