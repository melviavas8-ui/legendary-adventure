package klodovka.klaifmvp.account;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import klodovka.klaifmvp.account.auth.AuthenticationException;
import klodovka.klaifmvp.account.auth.DeviceCode;
import klodovka.klaifmvp.account.auth.FriendlyAuthException;
import klodovka.klaifmvp.account.auth.MicrosoftAuthApi;
import klodovka.klaifmvp.account.auth.MicrosoftAuthConfig;
import klodovka.klaifmvp.account.auth.OAuthTokens;

public final class MicrosoftLogin implements AutoCloseable {

    private volatile boolean cancelled;

    private final MicrosoftCredentialStore store;

    private volatile ScheduledFuture<?> poll;

    private final CompletableFuture<Session> result = new CompletableFuture<>();

    public static String errorMessage(Throwable failure) {
        FriendlyAuthException failure2 = FriendlyAuthException.friendlyInChain(failure);
        if (failure2 != null) {
            String var2 = failure2.key();
            return switch(var2) {
                case "ias.error.noXbox" ->
                    "Создайте профиль Xbox на xbox.com и повторите вход.";
                case "ias.error.xboxAdult" ->
                    "Проверьте возраст и разрешения семейной группы Microsoft.";
                case "ias.error.xboxAvailable" ->
                    "Xbox Live недоступен для этого аккаунта.";
                case "ias.error.cancel" ->
                    "Вход отменён в Microsoft.";
                case "ias.error.expired" ->
                    "Код истёк. Повторите вход.";
                case "ias.error.noProfile" ->
                    "У аккаунта нет профиля Minecraft Java. Проверьте лицензию и создайте игровой ник.";
                default ->
                    "Вход Microsoft не завершён. Проверьте лицензию Minecraft Java и повторите попытку.";
            };
        } else {
            return "Не удалось войти. Проверьте подключение и повторите попытку.";
        }
    }

    @Override
    public void close() {
        this.cancelled = true;
        if (this.poll != null) {
            this.poll.cancel(false);
        }
        this.result.cancel(false);
    }

    private void schedulePoll(DeviceCode deviceCode, long var2, long var4, Consumer<String> consumer) {
        if (!this.cancelled && !this.result.isDone()) {
            this.poll = MicrosoftAuthConfig.executor().schedule(() -> {
                if (!this.cancelled && !this.result.isDone()) {
                    if (System.nanoTime() >= var2) {
                        this.result.completeExceptionally(new IllegalStateException("Время входа истекло. Повторите попытку."));
                    } else {
                        try {
                            OAuthTokens oAuthTokens = MicrosoftAuthApi.dacToMsaMsr(deviceCode.device());
                            this.exchange(oAuthTokens, null, consumer).whenComplete(this::finish);
                        } catch (Exception failure) {
                            AuthenticationException failure2 = cause(failure, AuthenticationException.class);
                            if (failure2 != null) {
                                this.schedulePoll(deviceCode, var2, "slow_down".equals(failure2.getMessage()) ? var4 + 5L : var4, consumer);
                            } else {
                                this.result.completeExceptionally(failure);
                            }
                        }
                    }
                }
            }, var4, TimeUnit.SECONDS);
            if (this.cancelled) {
                this.poll.cancel(false);
            }
        }
    }

    private static <T extends Throwable> T cause(Throwable failure, Class<T> type) {
        int var2 = 0;
        while (failure != null && var2 < 32) {
            if (type.isInstance(failure)) {
                return (T) type.cast(failure);
            }
            var2++;
            failure = failure.getCause();
        }
        return null;
    }

    public CompletableFuture<Session> login(UUID uUID, Consumer<String> consumer) {
        if (this.cancelled) {
            return this.result;
        } else {
            consumer.accept("Обновляем вход Microsoft…");
            CompletableFuture.<String>supplyAsync(() -> {
                this.checkCancelled();
                try {
                    return this.store.load(uUID);
                } catch (Exception failure) {
                    throw new CompletionException(failure);
                }
            }, MicrosoftAuthConfig.executor())
                .thenCompose(MicrosoftAuthApi::msrToMsaMsr)
                .thenCompose(oAuthTokens -> this.exchange(oAuthTokens, uUID, consumer))
                .whenComplete(this::finish);
            return this.result;
        }
    }

    private CompletableFuture<Session> exchange(OAuthTokens oAuthTokens, UUID uUID, Consumer<String> consumer) {
        this.checkCancelled();
        if (uUID != null) {
            try {
                this.store.save(uUID, oAuthTokens.refresh());
            } catch (Exception failure) {
                return CompletableFuture.failedFuture(failure);
            }
        }
        consumer.accept("Подключаем Xbox Live…");
        return MicrosoftAuthApi.msaToXbl(oAuthTokens.access()).thenCompose(xboxToken -> {
            this.checkCancelled();
            consumer.accept("Проверяем Xbox Live…");
            return MicrosoftAuthApi.xblToXsts(xboxToken.token(), xboxToken.hash());
        }).thenCompose(xboxToken2 -> {
            this.checkCancelled();
            consumer.accept("Входим в Minecraft…");
            return MicrosoftAuthApi.xstsToMca(xboxToken2.token(), xboxToken2.hash());
        }).thenCompose(accessToken -> {
            this.checkCancelled();
            return MicrosoftAuthApi.mcaToMcp(accessToken).thenApply(minecraftProfile -> {
                this.checkCancelled();
                if (uUID != null && !uUID.equals(minecraftProfile.uuid())) {
                    throw new IllegalStateException("UUID аккаунта изменился. Добавьте аккаунт заново.");
                } else {
                    try {
                        this.store.save(minecraftProfile.uuid(), oAuthTokens.refresh());
                    } catch (Exception failure2) {
                        throw new CompletionException(failure2);
                    }
                    return new Session(minecraftProfile.name(), minecraftProfile.uuid(), accessToken);
                }
            });
        });
    }

    private void finish(Session session, Throwable failure) {
        if (!this.cancelled) {
            if (failure != null) {
                this.result.completeExceptionally(failure);
            } else {
                this.result.complete(session);
            }
        }
    }

    public CompletableFuture<Session> add(Consumer<Prompt> consumer, Consumer<String> consumer2) {
        if (this.cancelled) {
            return this.result;
        } else {
            consumer2.accept("Получаем код Microsoft…");
            MicrosoftAuthApi.requestDac().whenComplete((deviceCode, failure) -> {
                if (!this.cancelled) {
                    if (failure != null) {
                        this.result.completeExceptionally(failure);
                    } else {
                        consumer.accept(new Prompt(deviceCode.user(), deviceCode.uri()));
                        consumer2.accept("Войдите в Microsoft в открывшемся браузере");
                        long var5 = System.nanoTime() + deviceCode.expire().toNanos();
                        this.schedulePoll(deviceCode, var5, Math.max(1L, deviceCode.interval().toSeconds()), consumer2);
                    }
                }
            });
            return this.result;
        }
    }

    private void checkCancelled() {
        if (this.cancelled) {
            throw new CancellationException();
        }
    }

    public MicrosoftLogin(MicrosoftCredentialStore store) {
        this.store = store;
    }

    public record Prompt(String code, URI uri) {
    }

    public record Session(String name, UUID uuid, String accessToken) {

        @Override
        public String toString() {
            return "MicrosoftSession[" + this.name + ", " + this.uuid + "]";
        }
    }
}
