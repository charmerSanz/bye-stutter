package dev.igpusmooth.memory;

/** Pure arithmetic, independent of the game and the native allocator. */
public final class BufferSizing {
    public static final int INITIAL_LIMIT = 256 * 1024;
    public static final long MIN_TRIMMABLE_CAPACITY = 1024 * 1024;
    public static final long RETENTION_NANOS = 30_000_000_000L;
    private static final long MIB = 1024 * 1024;

    private BufferSizing() {}

    public static int initialCapacity(int requested) {
        // Preserve invalid inputs and small allocations rather than changing contracts.
        return Math.min(requested, INITIAL_LIMIT);
    }

    public static long trimTarget(long capacity, long initialCapacity, long peak) {
        if (capacity < MIN_TRIMMABLE_CAPACITY || peak < 0 || peak > capacity / 4) {
            return 0;
        }
        long target = Math.max(Math.max(initialCapacity, INITIAL_LIMIT), (peak * 2 + 4095) & ~4095L);
        return target <= capacity / 2 ? target : 0;
    }

    public static int poolLimit(int requested, int bytesPerPack, long heapMax, long physicalMemory) {
        if (requested <= 1 || bytesPerPack <= 0 || heapMax <= 0 || physicalMemory <= 0) {
            return requested;
        }
        // Budget by the original full pack size, not its reduced starting allocation:
        // builders may grow. This is a startup allocation limit, not a quality controller.
        long budget = Math.clamp(Math.min(physicalMemory / 128, heapMax / 16), 32 * MIB, 256 * MIB);
        long count = Math.max(1, budget / bytesPerPack);
        return (int) Math.min(requested, count);
    }
}
