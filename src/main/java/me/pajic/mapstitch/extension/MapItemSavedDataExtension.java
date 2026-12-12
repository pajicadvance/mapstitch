package me.pajic.mapstitch.extension;

import me.pajic.mapstitch.detail.MapDetail;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.jetbrains.annotations.Nullable;

public interface MapItemSavedDataExtension {
    Packet<?> mapstitch$forceUpdatePacket(MapId id, Player player);
    @Nullable MapDetail mapstitch$getDetail();
    MapDetail mapstitch$getOrCreateDetail();
    void mapstitch$setDetail(@Nullable MapDetail detail);
}
