package klodovka.klaifmvp.automation.auth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import klodovka.klaifmvp.config.ConfigFiles;

public final class ServerCredentialStore {

    private static final int GENERATED_PASSWORD_LENGTH = 20;

    private final Map<String, EncryptedCredential> credentials;

    private static final int FORMAT_VERSION = 1;

    private final Path directory;

    private final Path keyPath;

    private static final int GCM_IV_BYTES = 12;

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";

    private final Path credentialsPath;

    private final SecureRandom random = new SecureRandom();

    private static final String ALPHANUMERIC = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private static final byte[] DERIVATION_DOMAIN = "daamky:auto-auth:generated:v1\u0000".getBytes(StandardCharsets.UTF_8);

    private static final String DIGITS = "23456789";

    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";

    private static final int MASTER_KEY_BYTES = 32;

    private static final EnumSet<PosixFilePermission> DIRECTORY_PERMISSIONS = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE);

    private boolean credentialsLoaded;

    private byte[] masterKey;

    private static final EnumSet<PosixFilePermission> FILE_PERMISSIONS = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);

    private void loadCredentials() throws IOException {
        if (!this.credentialsLoaded) {
            this.credentialsLoaded = true;
            if (Files.exists(this.credentialsPath, LinkOption.NOFOLLOW_LINKS)) {
                rejectSymbolicLink(this.credentialsPath);
                applyFilePermissions(this.credentialsPath);
                this.credentials.clear();
                try {
                    JsonObject asJsonObject = JsonParser.parseString(Files.readString(this.credentialsPath, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                    if (asJsonObject.has("version") && asJsonObject.get("version").getAsInt() == 1) {
                        JsonObject asJsonObject2 = asJsonObject.getAsJsonObject("credentials");
                        if (asJsonObject2 != null) {
                            for (Entry entry : asJsonObject2.entrySet()) {
                                JsonObject asJsonObject3 = ((JsonElement) entry.getValue()).getAsJsonObject();
                                byte[] bytes = Base64.getDecoder().decode(asJsonObject3.get("iv").getAsString());
                                byte[] bytes2 = Base64.getDecoder().decode(asJsonObject3.get("ciphertext").getAsString());
                                if (bytes.length != 12 || bytes2.length == 0) {
                                    throw new IOException("Malformed AutoAuth credential entry");
                                }
                                this.credentials.put((String) entry.getKey(), new EncryptedCredential(bytes, bytes2));
                            }
                        }
                    } else {
                        throw new IOException("Unsupported AutoAuth credential format");
                    }
                } catch (IOException failure) {
                    this.credentials.clear();
                    this.credentialsLoaded = false;
                    throw failure;
                } catch (Exception failure2) {
                    this.credentials.clear();
                    this.credentialsLoaded = false;
                    throw new IOException("Failed to read AutoAuth credentials", failure2);
                }
            }
        }
    }

    public synchronized void saveCustomPassword(Scope scope, String var2) throws IOException, GeneralSecurityException {
        if (var2 != null && !var2.isEmpty()) {
            this.loadCredentials();
            String var3 = scopeHash(scope);
            byte[] bytes = new byte[12];
            this.random.nextBytes(bytes);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(1, new SecretKeySpec(this.masterKey(), "AES"), new GCMParameterSpec(128, bytes));
            cipher.updateAAD(var3.getBytes(StandardCharsets.US_ASCII));
            byte[] bytes2 = cipher.doFinal(var2.getBytes(StandardCharsets.UTF_8));
            this.credentials.put(var3, new EncryptedCredential(bytes, bytes2));
            this.saveCredentials();
        } else {
            throw new IllegalArgumentException("Password cannot be empty");
        }
    }

    public synchronized String generatedPassword(Scope scope) throws IOException, GeneralSecurityException {
        byte[] bytes = this.masterKey();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(bytes, "HmacSHA256"));
        mac.update(DERIVATION_DOMAIN);
        byte[] bytes2 = mac.doFinal(scope.canonical().getBytes(StandardCharsets.UTF_8));
        StringBuilder textBuilder = new StringBuilder(20);
        textBuilder.append(select("ABCDEFGHJKLMNPQRSTUVWXYZ", bytes2[0]));
        textBuilder.append(select("abcdefghijkmnopqrstuvwxyz", bytes2[1]));
        textBuilder.append(select("23456789", bytes2[2]));
        for (int index = 3; textBuilder.length() < 20; index++) {
            textBuilder.append(select("ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789", bytes2[index % bytes2.length]));
        }
        return textBuilder.toString();
    }

    public ServerCredentialStore(Path path) {
        this.credentials = new LinkedHashMap<>();
        this.directory = path.toAbsolutePath().normalize();
        this.keyPath = this.directory.resolve("master.key");
        this.credentialsPath = this.directory.resolve("credentials.json");
    }

    private byte[] masterKey() throws IOException {
        if (this.masterKey != null) {
            return this.masterKey;
        } else {
            this.secureDirectory();
            if (Files.exists(this.keyPath, LinkOption.NOFOLLOW_LINKS)) {
                rejectSymbolicLink(this.keyPath);
                applyFilePermissions(this.keyPath);
                byte[] masterKey = Files.readAllBytes(this.keyPath);
                if (masterKey.length != 32) {
                    throw new IOException("AutoAuth master key has an invalid length");
                } else {
                    this.masterKey = masterKey;
                    return masterKey;
                }
            } else if (Files.exists(this.credentialsPath, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("AutoAuth master key is missing");
            } else {
                byte[] masterKey2 = new byte[32];
                this.random.nextBytes(masterKey2);
                this.writeSecurely(this.keyPath, masterKey2);
                this.masterKey = masterKey2;
                return masterKey2;
            }
        }
    }

    private void writeSecurely(Path path, byte[] bytes) throws IOException {
        this.secureDirectory();
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            rejectSymbolicLink(path);
        }
        Path path2 = path.resolveSibling(path.getFileName() + ".tmp");
        Files.deleteIfExists(path2);
        if (Files.getFileAttributeView(this.directory, PosixFileAttributeView.class, LinkOption.NOFOLLOW_LINKS) != null) {
            Files.createFile(path2, PosixFilePermissions.asFileAttribute(FILE_PERMISSIONS));
            Files.write(path2, bytes, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } else {
            Files.write(path2, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        }
        applyFilePermissions(path2);
        try {
            Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException failure) {
            Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING);
        }
        applyFilePermissions(path);
    }

    public ServerCredentialStore() {
        this(ConfigFiles.resolve("secrets/auto-auth"));
    }

    public Path credentialsPath() {
        return this.credentialsPath;
    }

    private static void rejectSymbolicLink(Path path) throws IOException {
        if (Files.isSymbolicLink(path)) {
            throw new IOException("AutoAuth credential files cannot be symbolic links");
        }
    }

    private void saveCredentials() throws IOException {
        JsonObject json = new JsonObject();
        for (Entry entry : this.credentials.entrySet()) {
            JsonObject json2 = new JsonObject();
            json2.addProperty("iv", Base64.getEncoder().encodeToString(((EncryptedCredential) entry.getValue()).iv()));
            json2.addProperty("ciphertext", Base64.getEncoder().encodeToString(((EncryptedCredential) entry.getValue()).ciphertext()));
            json.add((String) entry.getKey(), json2);
        }
        JsonObject json3 = new JsonObject();
        json3.addProperty("version", 1);
        json3.add("credentials", json);
        this.writeSecurely(this.credentialsPath, json3.toString().getBytes(StandardCharsets.UTF_8));
    }

    public synchronized void removeCustomPassword(Scope scope) throws GeneralSecurityException, IOException {
        this.loadCredentials();
        if (this.credentials.remove(scopeHash(scope)) != null) {
            this.saveCredentials();
        }
    }

    private static String scopeHash(Scope scope) throws GeneralSecurityException {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = messageDigest.digest(scope.canonical().getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(bytes);
    }

    public synchronized Optional<String> loadCustomPassword(Scope scope) throws GeneralSecurityException, IOException {
        this.loadCredentials();
        String var2 = scopeHash(scope);
        EncryptedCredential encryptedCredential = this.credentials.get(var2);
        if (encryptedCredential == null) {
            return Optional.empty();
        } else {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, new SecretKeySpec(this.masterKey(), "AES"), new GCMParameterSpec(128, encryptedCredential.iv()));
            cipher.updateAAD(var2.getBytes(StandardCharsets.US_ASCII));
            byte[] bytes = cipher.doFinal(encryptedCredential.ciphertext());
            return Optional.of(new String(bytes, StandardCharsets.UTF_8));
        }
    }

    public Path keyPath() {
        return this.keyPath;
    }

    private static char select(String var0, byte var1) {
        return var0.charAt(Byte.toUnsignedInt(var1) % var0.length());
    }

    private static void applyFilePermissions(Path path) throws IOException {
        PosixFileAttributeView fileAttributeView = Files.getFileAttributeView(path, PosixFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (fileAttributeView != null) {
            Files.setPosixFilePermissions(path, FILE_PERMISSIONS);
        }
    }

    private void secureDirectory() throws IOException {
        Files.createDirectories(this.directory);
        rejectSymbolicLink(this.directory);
        PosixFileAttributeView fileAttributeView = Files.getFileAttributeView(this.directory, PosixFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (fileAttributeView != null) {
            Files.setPosixFilePermissions(this.directory, DIRECTORY_PERMISSIONS);
        }
    }

    record EncryptedCredential(byte[] iv, byte[] ciphertext) {
    }

    public record Scope(String server, String account) {

        String canonical() {
            return this.server + "\u0000" + this.account;
        }

        private static String normalizeIdentity(String var0, String var1) {
            if (var0 == null) {
                throw new IllegalArgumentException(var1 + " cannot be null");
            } else {
                String var2 = Normalizer.normalize(var0, Form.NFKC).trim().toLowerCase(Locale.ROOT);
                if (var2.isEmpty()) {
                    throw new IllegalArgumentException(var1 + " cannot be blank");
                } else {
                    return var2;
                }
            }
        }

        public Scope(String server, String account) {
            server = normalizeIdentity(server, "server");
            account = normalizeIdentity(account, "account");
            this.server = server;
            this.account = account;
        }
    }
}
