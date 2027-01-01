package id.autobreaker;

import java.nio.file.Files;
import java.nio.file.Path;

public class LogicTest {
    public static void main(String[] args) throws Exception {
        Path f = Files.createTempDirectory("ab").resolve("c.json");
        ModConfig c = ModConfig.load(f);
        check(c.allows("minecraft:short_grass") && !c.allows("minecraft:stone"));
        c.filter = ModConfig.Filter.BLACKLIST;
        check(c.allows("minecraft:stone") && !c.allows("minecraft:chest"));
        c.range = 99; c.intervalTicks = 0; c.save(f); c.save(f);
        ModConfig d = ModConfig.load(f);
        check(d.range == 4.5 && d.intervalTicks == 1 && d.filter == ModConfig.Filter.BLACKLIST);
        Files.writeString(f, "{rusak");
        check(ModConfig.load(f).filter == ModConfig.Filter.WHITELIST);
        RejectionTracker t = new RejectionTracker();
        check(!t.attempt(1, 0) && t.isBlocked(1, 10) && !t.isBlocked(1, 20));
        check(t.attempt(1, 20) && t.isBlocked(1, 500));
        t.forget(1);
        check(!t.isBlocked(1, 21) && !t.attempt(1, 21));
        System.out.println("SEMUA TES LOGIKA LULUS");
    }
    static void check(boolean b) { if (!b) throw new AssertionError(); }
}
