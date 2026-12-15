package dev.igpusmooth.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.jtracy.MemoryPool;
import dev.igpusmooth.memory.BufferSizing;
import dev.igpusmooth.memory.RetentionWindow;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ByteBufferBuilder.class)
abstract class ByteBufferBuilderMixin {
    @Shadow @Final private static MemoryUtil.MemoryAllocator ALLOCATOR;
    @Shadow @Final private static MemoryPool MEMORY_POOL;
    @Shadow long pointer;
    @Shadow private long capacity;
    @Shadow private long writeOffset;
    @Shadow private long nextResultOffset;
    @Shadow private int resultCount;

    @Unique private RetentionWindow igpuSmooth$retention;

    // Only the automatically growing one-argument constructor is changed.
    // exactlySized(int) and explicit (int,long) allocations keep their contract.
    @ModifyArg(method = "<init>(I)V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;<init>(IJ)V"), index = 0)
    private static int igpuSmooth$startSmaller(int requested) {
        return BufferSizing.initialCapacity(requested);
    }

    @Inject(method = "<init>(I)V", at = @At("RETURN"))
    private void igpuSmooth$trackGrowingBuffer(int requested, CallbackInfo ci) {
        igpuSmooth$retention = new RetentionWindow(capacity);
    }

    @Inject(method = "discardResults", at = @At("HEAD"))
    private void igpuSmooth$recordUse(CallbackInfo ci) {
        if (igpuSmooth$retention != null) {
            igpuSmooth$retention.record(writeOffset);
        }
    }

    @Inject(method = "discardResults", at = @At("RETURN"))
    private void igpuSmooth$releaseExcessCapacity(CallbackInfo ci) {
        if (igpuSmooth$retention == null || pointer == 0) {
            return;
        }
        boolean empty = resultCount == 0 && writeOffset == 0 && nextResultOffset == 0;
        long target = igpuSmooth$retention.onDiscard(capacity, empty, System.nanoTime());
        if (target == 0) {
            return;
        }

        // No live Result, unbuilt bytes, or active draw data can refer to this storage.
        // realloc failure preserves the old allocation: optional trimming must never
        // turn a successful frame into an allocation failure or lose the old pointer.
        long oldPointer = pointer;
        long replacement = ALLOCATOR.realloc(oldPointer, target);
        if (replacement == 0) {
            return;
        }
        MEMORY_POOL.free(oldPointer);
        MEMORY_POOL.malloc(replacement, (int) target);
        pointer = replacement;
        capacity = target;
    }
}
