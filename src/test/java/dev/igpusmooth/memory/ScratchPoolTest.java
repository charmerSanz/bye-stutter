package dev.igpusmooth.memory;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ScratchPoolTest {
    @Test void scopeRestoreHandlesEarlyReturnAndDeepUnwind() {
        var pool = new ReentrantScratchPool<>(Object::new);
        pool.restore(pool.depth());
        Object outer = pool.acquire();
        int mark = pool.depth();
        pool.acquire();
        pool.acquire();
        pool.restore(mark);
        assertEquals(1, pool.depth());
        pool.restore(0);
        assertSame(outer, pool.acquire());
        pool.release();
        assertThrows(IllegalArgumentException.class, () -> pool.restore(1));
    }
    @Test void nestedCallsNeverAliasAndSequentialCallsReuse() {
        var pool = new ReentrantScratchPool<>(Object::new);
        Object outer = pool.acquire();
        Object inner = pool.acquire();
        assertNotSame(outer, inner);
        pool.release();
        assertSame(inner, pool.acquire());
        pool.release();
        pool.release();
        assertSame(outer, pool.acquire());
        pool.release();
        assertThrows(IllegalStateException.class, pool::release);
    }
    @Test void deepRecursionIsNotRetainedAndExceptionsCanUnwind() {
        var pool = new ReentrantScratchPool<>(Object::new);
        for (int i=0;i<4;i++) pool.acquire();
        Object deep = pool.acquire();
        pool.release();
        assertNotSame(deep, pool.acquire());
        for (int i=0;i<5;i++) pool.release();
        Object first = pool.acquire();
        try { throw new RuntimeException("test"); } catch (RuntimeException expected) { }
        finally { pool.release(); }
        assertSame(first, pool.acquire());
        pool.release();
    }
    @Test void failedConstructionDoesNotConsumeSlot() {
        var pool = new ReentrantScratchPool<Object>(() -> { throw new IllegalStateException("factory failed"); });
        assertThrows(IllegalStateException.class, pool::acquire);
        assertThrows(IllegalStateException.class, pool::release);
    }
}
