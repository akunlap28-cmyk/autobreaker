package id.autobreaker;

import java.util.HashMap;
import java.util.Map;

/**
 * Mencegah spam ke server: posisi yang sudah dicoba diabaikan sementara.
 * Jika server menolak (proteksi/claim) dan block muncul lagi, jedanya panjang.
 */
public class RejectionTracker {
    static final long RETRY_TICKS = 20;
    static final long REJECT_TICKS = 600;
    static final long MEMORY_TICKS = 100;

    private record Entry(long blockedUntil, long attemptedAt) {}
    private final Map<Long, Entry> entries = new HashMap<>();

    public boolean isBlocked(long pos, long now) {
        Entry e = entries.get(pos);
        return e != null && now < e.blockedUntil;
    }

    /** @return true jika ini percobaan ulang yang menandakan penolakan. */
    public boolean attempt(long pos, long now) {
        entries.values().removeIf(e -> now >= e.blockedUntil && now - e.attemptedAt > MEMORY_TICKS);
        boolean again = entries.containsKey(pos);
        entries.put(pos, new Entry(now + (again ? REJECT_TICKS : RETRY_TICKS), now));
        return again;
    }

    /** Dipakai saat pemain sendiri membatalkan, supaya tidak dianggap ditolak server. */
    public void forget(long pos) {
        entries.remove(pos);
    }

    public void clear() {
        entries.clear();
    }
}
