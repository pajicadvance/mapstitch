package me.pajic.mapstitch.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.pajic.mapstitch.compat.AccessoryUtil;
import me.pajic.mapstitch.detail.MapDetail;
import me.pajic.mapstitch.detail.MapDetailStorage;
import me.pajic.mapstitch.extension.HoldingPlayerExtension;
import me.pajic.mapstitch.extension.MapItemSavedDataExtension;
import me.pajic.mapstitch.item.ModItems;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

//? >=26.1 {
import com.mojang.serialization.Codec;
//?} else {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.nbt.CompoundTag;
*///?}

@Mixin(MapItemSavedData.class)
public abstract class MapItemSavedDataMixin implements MapItemSavedDataExtension {

    @Shadow @Final private Map<Player, MapItemSavedData.HoldingPlayer> carriedByPlayers;

    @Unique private @Nullable MapDetail mapstitch$detail;

    @ModifyExpressionValue(
            method = "tickCarriedBy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Inventory;contains(Ljava/util/function/Predicate;)Z"
            )
    )
    private boolean checkAccessoryForAtlas(boolean original, @Local(argsOnly = true) Player tickingPlayer) {
        return original || (AccessoryUtil.INSTANCE != null && AccessoryUtil.INSTANCE.hasItem(ModItems.ATLAS, tickingPlayer));
    }

    @ModifyExpressionValue(
            //~ if <26.1 'calculateRotation' -> 'addDecoration'
            method = "calculateRotation",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;dimension:Lnet/minecraft/resources/ResourceKey;",
                    opcode = Opcodes.GETFIELD
            )
    )
    private ResourceKey<Level> preventPlayerMarkerSpin(ResourceKey<Level> original) {
        return Level.OVERWORLD;
    }

    //? >=26.1 {
    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"
            )
    )
    private static Codec<MapItemSavedData> addDetailToCodec(Codec<MapItemSavedData> original) {
        return MapDetailStorage.wrap(original);
    }
    //?} else {
    /*@ModifyReturnValue(
            method = "save",
            at = @At("RETURN")
    )
    private CompoundTag saveDetail(CompoundTag original) {
        byte[] detail = MapDetailStorage.save((MapItemSavedData) (Object) this);
        if (detail != null) original.putByteArray(MapDetailStorage.KEY, detail);
        return original;
    }

    @ModifyReturnValue(
            method = "load",
            at = @At("RETURN")
    )
    private static MapItemSavedData loadDetail(MapItemSavedData original, @Local(argsOnly = true) CompoundTag tag) {
        if (tag.contains(MapDetailStorage.KEY)) MapDetailStorage.load(original, tag.getByteArray(MapDetailStorage.KEY));
        return original;
    }
    *///?}

    @Override
    public Packet<?> mapstitch$forceUpdatePacket(MapId id, Player player) {
        MapItemSavedData.HoldingPlayer holdingPlayer = carriedByPlayers.get(player);
        return ((HoldingPlayerExtension) holdingPlayer).mapstitch$forceUpdatePacket(id);
    }

    @Override @Nullable
    public MapDetail mapstitch$getDetail() {
        return mapstitch$detail;
    }

    @Override
    public MapDetail mapstitch$getOrCreateDetail() {
        if (mapstitch$detail == null) mapstitch$detail = MapDetail.create();
        return mapstitch$detail;
    }

    @Override
    public void mapstitch$setDetail(@Nullable MapDetail detail) {
        mapstitch$detail = detail;
    }
}
