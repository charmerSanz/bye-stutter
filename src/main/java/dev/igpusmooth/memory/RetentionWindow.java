package dev.igpusmooth.memory;

/** One fixed-size observation window per allocator; never retains geometry or worlds. */
public final class RetentionWindow {
    private final long initialCapacity;
    private long start;
    private long peak;
    private boolean started;

    public RetentionWindow(long initialCapacity) {
        this.initialCapacity = initialCapacity;
    }

    public void record(long used) {
        peak = Math.max(peak, used);
    }

    public long onDiscard(long capacity, boolean completelyEmpty, long now) {
        if (!started) {
            start = now;
            started = true;
            return 0;
        }
        if (now - start < BufferSizing.RETENTION_NANOS) {
            return 0;
        }
        long target = completelyEmpty ? BufferSizing.trimTarget(capacity, initialCapacity, peak) : 0;
        // Any large workload in the preceding window prevents a shrink for that window.
        // Repeatedly used buffers retain capacity rather than reallocating every frame.
        start = now;
        peak = 0;
        return target;
    }
}
