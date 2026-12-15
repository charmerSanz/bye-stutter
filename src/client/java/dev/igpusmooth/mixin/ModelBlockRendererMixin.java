package dev.igpusmooth.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.igpusmooth.render.LightingScratch;
import java.util.List;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    @WrapOperation(method = "tesselateWithAO", at = @At(value = "NEW",
            target = "net/minecraft/client/renderer/block/ModelBlockRenderer$AmbientOcclusionRenderStorage"))
    private ModelBlockRenderer.AmbientOcclusionRenderStorage byeStutter$borrowAo(
            Operation<ModelBlockRenderer.AmbientOcclusionRenderStorage> original) {
        var storage = LightingScratch.AO.get().acquire();
        LightingScratch.reset(storage);
        return storage;
    }

    @WrapOperation(method = "tesselateWithoutAO", at = @At(value = "NEW",
            target = "net/minecraft/client/renderer/block/ModelBlockRenderer$CommonRenderStorage"))
    private ModelBlockRenderer.CommonRenderStorage byeStutter$borrowFlat(
            Operation<ModelBlockRenderer.CommonRenderStorage> original) {
        var storage = LightingScratch.FLAT.get().acquire();
        LightingScratch.reset(storage);
        return storage;
    }

    @WrapMethod(method = "tesselateWithAO")
    private void byeStutter$aoScope(BlockAndTintGetter world, List<BlockModelPart> parts, BlockState state,
            BlockPos pos, PoseStack poses, VertexConsumer consumer, boolean cull, int overlay, Operation<Void> original) {
        var pool = LightingScratch.AO.get();
        int mark = pool.depth();
        try {
            original.call(world, parts, state, pos, poses, consumer, cull, overlay);
        } finally {
            pool.restore(mark);
        }
    }

    @WrapMethod(method = "tesselateWithoutAO")
    private void byeStutter$flatScope(BlockAndTintGetter world, List<BlockModelPart> parts, BlockState state,
            BlockPos pos, PoseStack poses, VertexConsumer consumer, boolean cull, int overlay, Operation<Void> original) {
        var pool = LightingScratch.FLAT.get();
        int mark = pool.depth();
        try {
            original.call(world, parts, state, pos, poses, consumer, cull, overlay);
        } finally {
            pool.restore(mark);
        }
    }
}
