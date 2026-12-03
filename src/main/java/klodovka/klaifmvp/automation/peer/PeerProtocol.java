package klodovka.klaifmvp.automation.peer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import klodovka.klaifmvp.automation.ServerAmounts;

public final class PeerProtocol {

    public static final int TOKEN_BYTES = 32;

    private static final int MAC_BYTES = 32;

    private static final int VERSION = 1;

    private static final int MAGIC = 1112298329;

    public static final long MAX_CLOCK_SKEW_SECONDS = 20L;

    public static final int MAX_PACKET_BYTES = 768;

    public static byte[] encode(Payload payload, long var1, long var3, byte[] bytes) throws GeneralSecurityException, IOException {
        requireToken(bytes);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(buffer);
        try {
            dataOutputStream.writeInt(1112298329);
            dataOutputStream.writeByte(1);
            dataOutputStream.writeByte(payload.type().wireId);
            dataOutputStream.writeLong(var1);
            dataOutputStream.writeLong(var3);
            writeUuid(dataOutputStream, payload.sender());
            if (payload instanceof Status status) {
                writeProfile(dataOutputStream, status.profile());
                writePlayerName(dataOutputStream, status.playerName());
                int var10 = (status.canRequest() ? 1 : 0) | (status.canSend() ? 2 : 0);
                dataOutputStream.writeByte(var10);
            } else if (payload instanceof MoneyRequest moneyRequest) {
                writeUuid(dataOutputStream, moneyRequest.requestId());
                writeProfile(dataOutputStream, moneyRequest.profile());
                writePlayerName(dataOutputStream, moneyRequest.recipient());
                dataOutputStream.writeInt(moneyRequest.amount());
            }
        } catch (Throwable failure) {
            try {
                dataOutputStream.close();
            } catch (Throwable failure2) {
                failure.addSuppressed(failure2);
            }
            throw failure;
        }
        dataOutputStream.close();
        byte[] bytes2 = buffer.toByteArray();
        byte[] bytes3 = sign(bytes2, bytes);
        if (bytes2.length + bytes3.length > 768) {
            throw new IOException("Synchronization packet is too large");
        } else {
            ByteArrayOutputStream buffer2 = new ByteArrayOutputStream(bytes2.length + bytes3.length);
            buffer2.write(bytes2);
            buffer2.write(bytes3);
            return buffer2.toByteArray();
        }
    }

    private static UUID readUuid(DataInputStream dataInputStream) throws IOException {
        return new UUID(dataInputStream.readLong(), dataInputStream.readLong());
    }

    private static String readProfile(DataInputStream dataInputStream) throws IOException {
        String uTF = dataInputStream.readUTF();
        if (!uTF.matches("[A-Z_]{1,24}")) {
            throw new IOException("Invalid server profile");
        } else {
            return uTF;
        }
    }

    private static void writeUuid(DataOutputStream dataOutputStream, UUID uUID) throws IOException {
        dataOutputStream.writeLong(uUID.getMostSignificantBits());
        dataOutputStream.writeLong(uUID.getLeastSignificantBits());
    }

    private static void writePlayerName(DataOutputStream dataOutputStream, String var1) throws IOException {
        if (!ServerAmounts.isSafePlayerName(var1)) {
            throw new IOException("Invalid player name");
        } else {
            dataOutputStream.writeUTF(var1);
        }
    }

    private static void writeProfile(DataOutputStream dataOutputStream, String var1) throws IOException {
        String var2 = var1 == null ? "" : var1;
        if (!var2.matches("[A-Z_]{1,24}")) {
            throw new IOException("Invalid server profile");
        } else {
            dataOutputStream.writeUTF(var2);
        }
    }

    private static void requireToken(byte[] bytes) {
        if (bytes == null || bytes.length != 32) {
            throw new IllegalArgumentException("Synchronization token must contain 32 bytes");
        }
    }

    private static byte[] sign(byte[] bytes, byte[] bytes2) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(bytes2, "HmacSHA256"));
        return mac.doFinal(bytes);
    }

    private PeerProtocol() {
    }

    public static long nowSeconds() {
        return Instant.now().getEpochSecond();
    }

    public static Optional<Envelope> decode(byte[] bytes, byte[] bytes2, long var2) {
        if (bytes != null && bytes.length > 32 && bytes.length <= 768 && bytes2 != null && bytes2.length == 32) {
            int var4 = bytes.length - 32;
            byte[] bytes3 = new byte[var4];
            byte[] bytes4 = new byte[32];
            System.arraycopy(bytes, 0, bytes3, 0, var4);
            System.arraycopy(bytes, var4, bytes4, 0, 32);
            try {
                if (!MessageDigest.isEqual(bytes4, sign(bytes3, bytes2))) {
                    return Optional.empty();
                } else {
                    Optional<Envelope> optional;
                    try (DataInputStream dataInputStream = new DataInputStream(new ByteArrayInputStream(bytes3))) {
                        if (dataInputStream.readInt() != 1112298329 || dataInputStream.readUnsignedByte() != 1) {
                            return Optional.empty();
                        }
                        Type type = Type.fromWire(dataInputStream.readUnsignedByte());
                        if (type == null) {
                            return Optional.empty();
                        }
                        long timestampSeconds = dataInputStream.readLong();
                        if (timestampSeconds < var2 - 20L || timestampSeconds > var2 + 20L) {
                            return Optional.empty();
                        }
                        long nonce = dataInputStream.readLong();
                        UUID uuid = readUuid(dataInputStream);
                        Object payload;
                        if (type == Type.STATUS) {
                            String profile = readProfile(dataInputStream);
                            String uTF = dataInputStream.readUTF();
                            int unsignedByte = dataInputStream.readUnsignedByte();
                            if (!ServerAmounts.isSafePlayerName(uTF) || (unsignedByte & -4) != 0) {
                                return Optional.empty();
                            }
                            payload = new Status(uuid, profile, uTF, (unsignedByte & 1) != 0, (unsignedByte & 2) != 0);
                        } else {
                            UUID uuid2 = readUuid(dataInputStream);
                            String profile2 = readProfile(dataInputStream);
                            String uTF2 = dataInputStream.readUTF();
                            int amount = dataInputStream.readInt();
                            if (!ServerAmounts.isSafePlayerName(uTF2) || amount <= 0) {
                                return Optional.empty();
                            }
                            payload = new MoneyRequest(uuid, uuid2, profile2, uTF2, amount);
                        }
                        if (dataInputStream.available() != 0) {
                            return Optional.empty();
                        }
                        optional = Optional.of(new Envelope(timestampSeconds, nonce, (Payload) payload));
                    }
                    return optional;
                }
            } catch (IOException | RuntimeException | GeneralSecurityException failure) {
                return Optional.empty();
            }
        } else {
            return Optional.empty();
        }
    }

    public record Envelope(long timestampSeconds, long nonce, Payload payload) {
    }

    public record MoneyRequest(UUID sender, UUID requestId, String profile, String recipient, int amount) implements Payload {

        @Override
        public Type type() {
            return Type.MONEY_REQUEST;
        }
    }

    public sealed interface Payload permits Status, MoneyRequest {

        UUID sender();

        Type type();
    }

    public record Status(UUID sender, String profile, String playerName, boolean canRequest, boolean canSend) implements Payload {

        @Override
        public Type type() {
            return Type.STATUS;
        }
    }

    public static enum Type {

        STATUS(1), MONEY_REQUEST(2);

        // $VF: synthetic field
        private final int wireId;

        private Type(int wireId) {
            this.wireId = wireId;
        }

        private static Type fromWire(int var0) {
            for (Type type : values()) {
                if (type.wireId == var0) {
                    return type;
                }
            }
            return null;
        }
    }
}
