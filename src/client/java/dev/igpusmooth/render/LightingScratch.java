package dev.igpusmooth.render;

import dev.igpusmooth.memory.ReentrantScratchPool;
import java.util.Arrays;
import net.minecraft.client.renderer.block.ModelBlockRenderer;

public final class LightingScratch {
    public static final ThreadLocal<ReentrantScratchPool<ModelBlockRenderer.AmbientOcclusionRenderStorage>> AO =
            ThreadLocal.withInitial(() -> new ReentrantScratchPool<>(ModelBlockRenderer.AmbientOcclusionRenderStorage::new));
    public static final ThreadLocal<ReentrantScratchPool<ModelBlockRenderer.CommonRenderStorage>> FLAT =
            ThreadLocal.withInitial(() -> new ReentrantScratchPool<>(ModelBlockRenderer.CommonRenderStorage::new));

    private LightingScratch() {}

    public static void reset(ModelBlockRenderer.CommonRenderStorage storage) {
        storage.scratchPos.set(0, 0, 0);
        storage.faceCubic = false;
        storage.facePartial = false;
        Arrays.fill(storage.brightness, 0);
        Arrays.fill(storage.lightmap, 0);
        storage.tintCacheIndex = -1;
        storage.tintCacheValue = 0;
        if (storage instanceof ModelBlockRenderer.AmbientOcclusionRenderStorage ao) {
            Arrays.fill(ao.faceShape, 0);
        }
    }
}
