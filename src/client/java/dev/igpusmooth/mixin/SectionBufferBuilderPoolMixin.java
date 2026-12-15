package dev.igpusmooth.mixin;

import dev.igpusmooth.IgpuSmoothClient;
import dev.igpusmooth.memory.BufferSizing;
import java.lang.management.ManagementFactory;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SectionBufferBuilderPool.class)
abstract class SectionBufferBuilderPoolMixin {
    @ModifyVariable(method = "allocate", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static int igpuSmooth$budgetNativeBuilders(int requested) {
        if (!(ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os)) {
            return requested;
        }
        int limit = BufferSizing.poolLimit(requested, SectionBufferBuilderPack.TOTAL_BUFFERS_SIZE,
                Runtime.getRuntime().maxMemory(), os.getTotalMemorySize());
        if (limit < requested) {
            IgpuSmoothClient.LOGGER.info("Native chunk-builder budget: {} -> {} packs (view distance unchanged).", requested, limit);
        }
        return limit;
    }
}
