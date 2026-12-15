package dev.igpusmooth.memory;

import java.util.function.Supplier;

/** Owned by one thread; only four nesting levels are retained, with no world references. */
public final class ReentrantScratchPool<T> {
    private final Object[] retained = new Object[4];
    private final Supplier<T> factory;
    private int depth;

    public ReentrantScratchPool(Supplier<T> factory) { this.factory = factory; }

    @SuppressWarnings("unchecked")
    public T acquire() {
        int index = depth;
        T value;
        if (index < retained.length) {
            value = (T) retained[index];
            if (value == null) retained[index] = value = factory.get();
        } else {
            value = factory.get();
        }
        depth++;
        return value;
    }

    public void release() {
        if (depth == 0) throw new IllegalStateException("Unbalanced scratch release");
        depth--;
    }

    public int depth() { return depth; }

    public void restore(int mark) {
        if (mark < 0 || mark > depth) throw new IllegalArgumentException("Invalid scratch scope");
        depth = mark;
    }
}
