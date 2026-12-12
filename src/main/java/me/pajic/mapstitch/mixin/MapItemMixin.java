package me.pajic.mapstitch.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.google.common.collect.LinkedHashMultiset;
import com.google.common.collect.Multiset;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.detail.MapDetailRecorder;
import me.pajic.mapstitch.nethermap.ImprovedNetherMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? <26.1 {
/*import me.pajic.mapstitch.component.ModDataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
*///?}

@Mixin(MapItem.class)
public abstract class MapItemMixin {

    @ModifyExpressionValue(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/dimension/DimensionType;hasCeiling()Z"
            )
    )
    private boolean removeNetherCeilingCheck(boolean original, @Local(argsOnly = true) Level level) {
        return !ImprovedNetherMap.dimensionAllowed(level.dimension()) && original;
    }

    @ModifyExpressionValue(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/LevelChunk;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"
            )
    )
    private int modifyNetherMapHeight(int original, @Local(argsOnly = true) Level level, @Local(ordinal = 0) BlockPos.MutableBlockPos blockPos) {
        if (level.dimensionType().hasCeiling() && ImprovedNetherMap.dimensionAllowed(level.dimension())) {
            return switch (MapStitch.CONFIG.netherMap.mode.get()) {
                case DYNAMIC -> ImprovedNetherMap.getDynamicHeight(level, blockPos, original);
                case STATIC -> MapStitch.CONFIG.netherMap.staticModeHeight.get();
            };
        }
        return original;
    }

    @WrapOperation(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/LinkedHashMultiset;create()Lcom/google/common/collect/LinkedHashMultiset;"
            )
    )
    private LinkedHashMultiset<?> beginDetailPixel(Operation<LinkedHashMultiset<?>> original) {
        MapDetailRecorder.beginPixel();
        return original.call();
    }

    @WrapOperation(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/Multiset;add(Ljava/lang/Object;)Z"
            )
    )
    private boolean sampleDetail(
            Multiset<Object> instance,
            Object color,
            Operation<Boolean> original,
            @Local(argsOnly = true) Level level,
            @Local(ordinal = 0) BlockState state,
            @Local(ordinal = 0) BlockPos.MutableBlockPos blockPos
    ) {
        MapDetailRecorder.sample(level, state, blockPos, color);
        return original.call(instance, color);
    }

    @WrapOperation(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/LevelChunk;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                    ordinal = 1
            )
    )
    private BlockState countDetailWaterDepth(LevelChunk instance, BlockPos blockPos, Operation<BlockState> original) {
        MapDetailRecorder.countWater();
        return original.call(instance, blockPos);
    }

    @WrapOperation(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;updateColor(IIB)Z"
            )
    )
    private boolean recordDetailPixel(
            MapItemSavedData instance,
            int i, int j,
            byte b,
            Operation<Boolean> original,
            @Local(argsOnly = true) Level level
    ) {
        boolean result = original.call(instance, i, j, b);
        MapDetailRecorder.endPixel(level, instance, i, j);
        return result;
    }

    //? <26.1 {
    /*@Inject(
            method = "getUpdatePacket",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;getUpdatePacket(Lnet/minecraft/world/level/saveddata/maps/MapId;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/network/protocol/Packet;"
            )
    )
    private void addMapOriginData(ItemStack stack, Level level, Player player, CallbackInfoReturnable<Packet<?>> cir, @Local MapItemSavedData data) {
        Vector2i center = stack.get(ModDataComponents.MAP_CENTER);
        if (center == null || center.x != data.centerX || center.y != data.centerZ) {
            stack.set(ModDataComponents.MAP_CENTER, new Vector2i(data.centerX, data.centerZ));
        }
    }
    *///?}
}
