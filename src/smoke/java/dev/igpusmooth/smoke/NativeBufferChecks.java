package dev.igpusmooth.smoke;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import dev.igpusmooth.memory.BufferSizing;
import dev.igpusmooth.memory.RetentionWindow;
import java.lang.reflect.Field;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.LoggerFactory;
import dev.igpusmooth.render.LightingScratch;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import java.util.List;
import java.util.Collections;
import dev.igpusmooth.smoke.mixin.BufferAccessor;

/** Not included in the player JAR. Exercises the actual mixin-transformed allocator. */
public final class NativeBufferChecks implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        try {
            runChecks();
            runLightingChecks();
            LoggerFactory.getLogger("igpu_smooth_test").info("NATIVE BUFFER CHECKS PASSED: seed allocations, growth, live batches, retained bytes, trim, fixed-size contract, close, chunk pack.");
        } catch (Exception e) {
            throw new IllegalStateException("Native buffer verification failed", e);
        }
    }

    private static void runLightingChecks() {
        var renderer = new ModelBlockRenderer(null);
        var poses = new PoseStack();
        for (int i = 0; i < 100; i++) {
            renderer.tesselateWithAO(null, List.of(), null, BlockPos.ZERO, poses, null, true, 0);
            renderer.tesselateWithoutAO(null, List.of(), null, BlockPos.ZERO, poses, null, true, 0);
        }
        check(LightingScratch.AO.get().depth() == 0, "AO scope leak");
        check(LightingScratch.FLAT.get().depth() == 0, "flat scope leak");
        try {
            renderer.tesselateWithAO(null, Collections.singletonList(null), null, BlockPos.ZERO, poses, null, true, 0);
            throw new AssertionError("expected rendering exception");
        } catch (NullPointerException expected) { }
        check(LightingScratch.AO.get().depth() == 0, "exception leaked AO scope");
        var pool = LightingScratch.AO.get();
        var first = pool.acquire();
        first.tintCacheIndex = 123;
        first.tintCacheValue = 456;
        first.brightness[0] = 1;
        first.lightmap[0] = 999;
        first.faceCubic = first.facePartial = true;
        first.faceShape[0] = 1;
        first.scratchPos.set(5, 6, 7);
        pool.release();
        renderer.tesselateWithAO(null, List.of(), null, BlockPos.ZERO, poses, null, true, 0);
        var reused = pool.acquire();
        check(first == reused, "lighting storage was not reused");
        check(reused.tintCacheIndex == -1 && reused.tintCacheValue == 0 && reused.brightness[0] == 0
                && reused.lightmap[0] == 0 && !reused.faceCubic && !reused.facePartial
                && reused.faceShape[0] == 0 && reused.scratchPos.equals(BlockPos.ZERO), "stale lighting state");
        pool.release();
        LoggerFactory.getLogger("bye_stutter_test").info("LIGHTING SCRATCH CHECKS PASSED: AO/flat hooks, reuse, reset and exception unwind.");
    }

    private static void runChecks() throws Exception {
        try (ByteBufferBuilder buffer = new ByteBufferBuilder(4 * 1024 * 1024)) {
            BufferAccessor state = (BufferAccessor) buffer;
            check(state.igpuSmoothTest$capacity() == 262_144, "seed not reduced");
            int bytes = 3 * 1024 * 1024;
            long pointer = buffer.reserve(bytes);
            MemoryUtil.memSet(pointer, 0x5a, bytes);
            ByteBufferBuilder.Result first = buffer.build();
            check(first != null && first.byteBuffer().get(bytes - 1) == 0x5a, "geometry lost during growth");
            buffer.reserve(64);
            ByteBufferBuilder.Result second = buffer.build();
            ageWindow(buffer);
            long fullCapacity = state.igpuSmoothTest$capacity();
            first.close();
            check(state.igpuSmoothTest$resultCount() == 1 && state.igpuSmoothTest$capacity() == fullCapacity, "trimmed storage with a live batch");
            second.close();
            check(state.igpuSmoothTest$capacity() == fullCapacity, "large observed workload must prevent shrink");

            // Make a synthetic completed low-use window without sleeping a minute.
            // No clock changes or special switches exist in the player mod.
            ageWindow(buffer);
            pointer = buffer.reserve(64);
            MemoryUtil.memPutInt(pointer, 0x12345678);
            ByteBufferBuilder.Result small = buffer.build();
            check(small.byteBuffer().getInt(0) == 0x12345678, "small geometry was corrupted");
            small.close();
            check(state.igpuSmoothTest$capacity() == 262_144, "oversized empty buffer not trimmed");
            pointer = buffer.reserve(128);
            MemoryUtil.memPutLong(pointer, 0x1122334455667788L);
            try (ByteBufferBuilder.Result afterTrim = buffer.build()) {
                check(afterTrim.byteBuffer().getLong(0) == 0x1122334455667788L, "trim broke future allocations");
            }
            // Pending unbuilt bytes must survive the compaction path.
            buffer.reserve(8);
            ByteBufferBuilder.Result batch = buffer.build();
            pointer = buffer.reserve(8);
            MemoryUtil.memPutLong(pointer, 123456789L);
            batch.close();
            try (ByteBufferBuilder.Result remainder = buffer.build()) {
                check(remainder.byteBuffer().getLong(0) == 123456789L, "unbuilt remainder lost");
            }
        }
        try (ByteBufferBuilder fixed = ByteBufferBuilder.exactlySized(2 * 1024 * 1024)) {
            check(((BufferAccessor) fixed).igpuSmoothTest$capacity() == 2 * 1024 * 1024, "fixed-sized contract changed");
            fixed.reserve(2 * 1024 * 1024);
            try {
                fixed.reserve(1);
                throw new AssertionError("fixed capacity no longer enforced");
            } catch (IllegalArgumentException expected) { /* original contract */ }
        }
        ByteBufferBuilder closed = new ByteBufferBuilder(1024);
        closed.close();
        closed.close();
        try {
            closed.build();
            throw new AssertionError("closed buffer was usable");
        } catch (IllegalStateException expected) { /* original contract */ }

        try (SectionBufferBuilderPack pack = new SectionBufferBuilderPack()) {
            long total = 0;
            for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
                total += ((BufferAccessor) pack.buffer(layer)).igpuSmoothTest$capacity();
            }
            check(total == 787_968, "unexpected chunk-pack seed allocation: " + total);
            LoggerFactory.getLogger("igpu_smooth_test").info("Chunk-pack reserved bytes: vanilla={}, mod={}", SectionBufferBuilderPack.TOTAL_BUFFERS_SIZE, total);
        }
    }

    private static void ageWindow(ByteBufferBuilder buffer) throws Exception {
        for (Field field : ByteBufferBuilder.class.getDeclaredFields()) {
            if (field.getType() == RetentionWindow.class) {
                field.setAccessible(true);
                RetentionWindow window = (RetentionWindow) field.get(buffer);
                Field start = RetentionWindow.class.getDeclaredField("start");
                Field peak = RetentionWindow.class.getDeclaredField("peak");
                Field started = RetentionWindow.class.getDeclaredField("started");
                start.setAccessible(true);
                peak.setAccessible(true);
                started.setAccessible(true);
                start.setLong(window, System.nanoTime() - BufferSizing.RETENTION_NANOS - 1);
                peak.setLong(window, 0);
                started.setBoolean(window, true);
                return;
            }
        }
        throw new AssertionError("retention mixin missing");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
