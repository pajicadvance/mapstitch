package me.pajic.mapstitch.detail;

import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.extension.MapItemSavedDataExtension;
import me.pajic.mapstitch.networking.payload.C2SRequestMapDetails;
import me.pajic.mapstitch.networking.payload.S2CFoliageColors;
import me.pajic.mapstitch.networking.payload.S2CMapDetail;
import me.pajic.mapstitch.platform.MultiLoaderUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class MapDetailSync {

    private static final int FLUSH_INTERVAL = 10;
    private static final int MAX_SUBSCRIPTIONS = 8192;
    private static final Map<MapItemSavedData, Subscription> SUBSCRIPTIONS = new IdentityHashMap<>();
    private static final Map<UUID, Set<MapItemSavedData>> PLAYER_SUBSCRIPTIONS = new HashMap<>();
    private static final Set<MapItemSavedData> DIRTY = Collections.newSetFromMap(new IdentityHashMap<>());
    private static int ticks;

    public static boolean enabled() {
        return MapStitch.CONFIG.detailedMaps.get();
    }

    public static void markDirty(MapItemSavedData data) {
        DIRTY.add(data);
    }

    public static void handleRequest(C2SRequestMapDetails payload, Player sender) {
        if (!(sender instanceof ServerPlayer player)) return;
        if (!enabled()) {
            for (C2SRequestMapDetails.Entry entry : payload.entries()) {
                MultiLoaderUtil.INSTANCE.s2c(player, S2CMapDetail.status(entry.mapId(), S2CMapDetail.Kind.UNAVAILABLE));
            }
            return;
        }
        Set<MapItemSavedData> subscribed = PLAYER_SUBSCRIPTIONS.computeIfAbsent(player.getUUID(), u -> Collections.newSetFromMap(new IdentityHashMap<>()));
        for (C2SRequestMapDetails.Entry entry : payload.entries()) {
            MapId mapId = new MapId(entry.mapId());
            MapItemSavedData data = player.level().getMapData(mapId);
            if (data == null) {
                MultiLoaderUtil.INSTANCE.s2c(player, S2CMapDetail.status(entry.mapId(), S2CMapDetail.Kind.UNAVAILABLE));
                continue;
            }
            if (subscribed.size() < MAX_SUBSCRIPTIONS && subscribed.add(data)) {
                SUBSCRIPTIONS.computeIfAbsent(data, d -> new Subscription(mapId, new ArrayList<>())).players.add(player);
            }
            MapDetail detail = ((MapItemSavedDataExtension) data).mapstitch$getDetail();
            if (detail == null) {
                MultiLoaderUtil.INSTANCE.s2c(player, S2CMapDetail.status(entry.mapId(), S2CMapDetail.Kind.UNAVAILABLE));
                continue;
            }
            if (detail.hasPendingChanges()) flush(data, detail);
            if (detail.nonce() == entry.nonce() && detail.revision() == entry.revision()) {
                MultiLoaderUtil.INSTANCE.s2c(player, S2CMapDetail.status(entry.mapId(), S2CMapDetail.Kind.UP_TO_DATE));
            } else {
                MultiLoaderUtil.INSTANCE.s2c(player, new S2CMapDetail(entry.mapId(), S2CMapDetail.Kind.FULL, detail.encodeFull()));
            }
        }
    }

    public static void tick(MinecraftServer server) {
        if (++ticks < FLUSH_INTERVAL) return;
        ticks = 0;
        if (DIRTY.isEmpty()) return;
        List<MapItemSavedData> dirty = new ArrayList<>(DIRTY);
        DIRTY.clear();
        for (MapItemSavedData data : dirty) {
            MapDetail detail = ((MapItemSavedDataExtension) data).mapstitch$getDetail();
            if (detail != null && detail.hasPendingChanges()) flush(data, detail);
        }
    }

    private static void flush(MapItemSavedData data, MapDetail detail) {
        byte[] patch = detail.flush();
        Subscription subscription = SUBSCRIPTIONS.get(data);
        if (patch == null || subscription == null) return;
        S2CMapDetail payload = new S2CMapDetail(subscription.mapId.id(), S2CMapDetail.Kind.PATCH, patch);
        for (ServerPlayer player : subscription.players) MultiLoaderUtil.INSTANCE.s2c(player, payload);
    }

    public static void sendFoliageColors(ServerPlayer player) {
        if (!enabled()) return;
        MultiLoaderUtil.INSTANCE.s2c(player, new S2CFoliageColors(FoliageColors.export(player.level().getServer())));
    }

    public static void sendFoliageColorsToAll(MinecraftServer server) {
        if (!enabled()) return;
        S2CFoliageColors payload = new S2CFoliageColors(FoliageColors.export(server));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) MultiLoaderUtil.INSTANCE.s2c(player, payload);
    }

    public static void removePlayer(ServerPlayer player) {
        Set<MapItemSavedData> subscribed = PLAYER_SUBSCRIPTIONS.remove(player.getUUID());
        if (subscribed == null) return;
        for (MapItemSavedData data : subscribed) {
            Subscription subscription = SUBSCRIPTIONS.get(data);
            if (subscription == null) continue;
            subscription.players.removeIf(serverPlayer -> serverPlayer.getUUID().equals(player.getUUID()));
            if (subscription.players.isEmpty()) SUBSCRIPTIONS.remove(data);
        }
    }

    public static void clear() {
        SUBSCRIPTIONS.clear();
        PLAYER_SUBSCRIPTIONS.clear();
        DIRTY.clear();
        ticks = 0;
    }

    private record Subscription(MapId mapId, List<ServerPlayer> players) {}
}
