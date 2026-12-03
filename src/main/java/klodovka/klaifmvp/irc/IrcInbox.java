package klodovka.klaifmvp.irc;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;

public final class IrcInbox {

    private long nextAt;

    static final long MAX_CONTINUOUS_MS = 5000L;

    private final LinkedHashMap<String, Integer> unread = new LinkedHashMap<>();

    private Notice current;

    private final ArrayDeque<Notice> queue = new ArrayDeque<>();

    static final long DISPLAY_MS = 2500L;

    public void dismiss(String var1) {
        if (this.current != null && this.current.sender().equalsIgnoreCase(var1)) {
            this.current = null;
        }
    }

    public int unread(String var1) {
        return this.unread.getOrDefault(key(var1), 0);
    }

    public void read(String var1) {
        this.unread.remove(key(var1));
        this.queue.removeIf(notice -> notice.sender().equalsIgnoreCase(var1));
        if (this.current != null && this.current.sender().equalsIgnoreCase(var1)) {
            this.current = null;
        }
    }

    public Notice active(long started) {
        if (this.current != null && started >= this.current.until()) {
            this.current = null;
            this.nextAt = started + 350L;
        }
        if (this.current == null && started >= this.nextAt && !this.queue.isEmpty()) {
            Notice notice = this.queue.removeFirst();
            this.current = new Notice(notice.sender(), notice.preview(), notice.count(), started, started + 2500L);
        }
        return this.current;
    }

    private static String key(String var0) {
        return var0.toLowerCase(Locale.ROOT);
    }

    public void receive(String sender, String preview, long var3) {
        int count = Math.min(99, this.unread(sender) + 1);
        this.unread.put(key(sender), count);
        while (this.unread.size() > 128) {
            this.unread.remove(this.unread.keySet().iterator().next());
        }
        if (this.current != null && this.current.sender().equalsIgnoreCase(sender) && var3 < this.current.until()) {
            this.current = new Notice(
                sender, 
                preview, 
                count, 
                this.current.started(), 
                Math.min(this.current.started() + 5000L, var3 + 2500L));
        } else {
            this.queue.removeIf(notice -> notice.sender().equalsIgnoreCase(sender));
            while (this.queue.size() >= 8) {
                this.queue.removeFirst();
            }
            this.queue.addLast(new Notice(sender, preview, count, 0L, 0L));
        }
    }

    public record Notice(String sender, String preview, int count, long started, long until) {
    }
}
