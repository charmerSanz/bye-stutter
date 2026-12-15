package dev.igpusmooth.smoke.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ByteBufferBuilder.class)
public interface BufferAccessor {
    @Accessor("capacity") long igpuSmoothTest$capacity();
    @Accessor("resultCount") int igpuSmoothTest$resultCount();
}
