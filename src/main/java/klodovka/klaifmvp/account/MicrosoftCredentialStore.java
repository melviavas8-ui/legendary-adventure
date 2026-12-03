package klodovka.klaifmvp.account;

import java.nio.file.Path;
import java.util.UUID;
import klodovka.klaifmvp.automation.auth.ServerCredentialStore;
import klodovka.klaifmvp.automation.auth.ServerCredentialStore.Scope;
import klodovka.klaifmvp.config.ConfigFiles;

public final class MicrosoftCredentialStore {

    private final ServerCredentialStore credentials;

    private Scope scope(UUID uUID) {
        return new Scope("microsoft-minecraft", uUID.toString());
    }

    public MicrosoftCredentialStore() {
        this(ConfigFiles.resolve("secrets/microsoft"));
    }

    public String load(UUID uUID) throws Exception {
        return this.credentials.loadCustomPassword(this.scope(uUID))
            .orElseThrow(() -> new IllegalStateException("Сохранённый вход не найден. Добавьте Microsoft аккаунт заново."));
    }

    public void save(UUID uUID, String var2) throws Exception {
        this.credentials.saveCustomPassword(this.scope(uUID), var2);
    }

    public void remove(UUID uUID) throws Exception {
        this.credentials.removeCustomPassword(this.scope(uUID));
    }

    public MicrosoftCredentialStore(Path path) {
        this.credentials = new ServerCredentialStore(path);
    }
}
