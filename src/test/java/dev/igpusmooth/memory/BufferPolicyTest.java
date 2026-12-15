package dev.igpusmooth.memory;

import java.util.Random;
import org.junit.jupiter.api.Test;

public final class BufferPolicyTest {
    private static int checks;

    @Test
    void allocationAndLifetimeInvariants() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        check(BufferSizing.initialCapacity(1536) == 1536, "small buffers must not grow");
        check(BufferSizing.initialCapacity(4 * 1024 * 1024) == 256 * 1024, "large seed allocation is reduced");
        check(BufferSizing.initialCapacity(-1) == -1, "invalid constructor input preserved");
        check(BufferSizing.trimTarget(4_194_304, 262_144, 3_000_000) == 0, "recent large workload retains memory");
        check(BufferSizing.trimTarget(4_194_304, 262_144, 100_000) == 262_144, "small workload releases oversized memory");

        RetentionWindow window = new RetentionWindow(262_144);
        window.record(4_000_000);
        check(window.onDiscard(4_194_304, true, 0) == 0, "first event never reallocates");
        check(window.onDiscard(4_194_304, true, BufferSizing.RETENTION_NANOS) == 0, "large workload blocks first shrink");
        window.record(64);
        check(window.onDiscard(4_194_304, false, 2 * BufferSizing.RETENTION_NANOS) == 0, "live results or unbuilt bytes prohibit shrink");
        window.record(64);
        check(window.onDiscard(4_194_304, true, 3 * BufferSizing.RETENTION_NANOS - 1) == 0, "cooldown must elapse");
        check(window.onDiscard(4_194_304, true, 3 * BufferSizing.RETENTION_NANOS) == 262_144, "empty low-use buffer can shrink");
        check(window.onDiscard(4_194_304, true, 3 * BufferSizing.RETENTION_NANOS + 1) == 0, "no repeated shrink per frame");

        Random random = new Random(0x1_21_11);
        for (int i = 0; i < 50_000; i++) {
            long capacity = 1_048_576L + random.nextInt(Integer.MAX_VALUE - 1_048_576);
            long peak = random.nextLong(capacity + 1);
            long target = BufferSizing.trimTarget(capacity, 262_144, peak);
            check(target == 0 || (target >= 262_144 && target >= peak * 2 && target <= capacity / 2), "trim must retain headroom and produce material savings");
            int requested = 1 + random.nextInt(256);
            long physical = (1L + random.nextInt(128)) * 1024 * 1024 * 1024;
            long heap = (1L + random.nextInt(16)) * 1024 * 1024 * 1024;
            int count = BufferSizing.poolLimit(requested, 9_176_576, heap, physical);
            check(count >= 1 && count <= requested, "pool always makes progress and never increases concurrency");
            check((long) count * 9_176_576 <= 256L * 1024 * 1024, "native pool respects upper budget");
        }
        check(BufferSizing.poolLimit(12, 9_176_576, 2L << 30, -1) == 12, "unavailable metrics preserve vanilla behavior");
        System.out.println("Buffer policy: " + checks + " invariant checks passed.");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
