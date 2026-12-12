package me.pajic.mapstitch.detail;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.networking.payload.C2SRequestMapDetails;
import me.pajic.mapstitch.networking.payload.S2CMapDetail;
import me.pajic.mapstitch.platform.MultiLoaderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClientMapDetails {

    private static final long RETRY_DELAY = 30_000;
    private static final long SAVE_DELAY = 5_000;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MapStitch map detail cache");
        thread.setDaemon(true);
        return thread;
    });
    private static final Int2ObjectMap<Entry> ENTRIES = new Int2ObjectOpenHashMap<>();
    private static final Queue<CacheResult> LOADED = new ConcurrentLinkedQueue<>();
    private static final List<C2SRequestMapDetails.Entry> REQUESTS = new ArrayList<>();
    private static final IntLinkedOpenHashSet UNSAVED = new IntLinkedOpenHashSet();
    private static @Nullable Object connection;
    private static @Nullable Path cacheDir;
    private static int session;
    private static long lastSave;

    @Nullable
    public static MapDetail get(int mapId) {
        if (!checkConnection()) return null;
        Entry entry = ENTRIES.get(mapId);
        if (entry == null) {
            entry = new Entry();
            ENTRIES.put(mapId, entry);
            loadFromCache(mapId);
            return null;
        }
        if (entry.status == Status.UNAVAILABLE && System.currentTimeMillis() >= entry.retryAt) {
            entry.status = Status.REQUESTED;
            request(mapId, entry.detail);
        }
        return entry.detail;
    }

    public static void tick() {
        if (!checkConnection()) return;
        CacheResult result;
        while ((result = LOADED.poll()) != null) {
            if (result.session != session) continue;
            Entry entry = ENTRIES.get(result.mapId);
            if (entry == null || entry.status != Status.LOADING) continue;
            if (result.data != null) {
                try {
                    entry.detail = MapDetail.decode(result.data);
                } catch (IOException e) {
                    entry.detail = null;
                }
            }
            entry.status = Status.REQUESTED;
            request(result.mapId, entry.detail);
        }
        for (int start = 0; start < REQUESTS.size(); start += C2SRequestMapDetails.MAX_ENTRIES) {
            int end = Math.min(REQUESTS.size(), start + C2SRequestMapDetails.MAX_ENTRIES);
            MultiLoaderUtil.INSTANCE.c2s(new C2SRequestMapDetails(new ArrayList<>(REQUESTS.subList(start, end))));
        }
        REQUESTS.clear();
        long now = System.currentTimeMillis();
        if (!UNSAVED.isEmpty() && now - lastSave >= SAVE_DELAY) {
            lastSave = now;
            for (int mapId : UNSAVED) {
                Entry entry = ENTRIES.get(mapId);
                if (entry != null && entry.detail != null) save(mapId, entry.detail.encodeFull());
            }
            UNSAVED.clear();
        }
    }

    public static void handle(S2CMapDetail payload) {
        if (!checkConnection()) return;
        Entry entry = ENTRIES.get(payload.mapId());
        if (entry == null) return;
        switch (payload.kind()) {
            case FULL -> {
                try {
                    entry.detail = MapDetail.decode(payload.data());
                    entry.status = Status.READY;
                    UNSAVED.add(payload.mapId());
                } catch (IOException e) {
                    MapStitch.LOGGER.warn("Received invalid map detail data for map {}", payload.mapId(), e);
                    markUnavailable(payload.mapId(), entry);
                }
            }
            case PATCH -> {
                if (entry.status != Status.READY || entry.detail == null) return;
                try {
                    MapDetail.Header header = MapDetail.readHeader(payload.data());
                    if (header.nonce() == entry.detail.nonce() && header.revision() == entry.detail.revision() + 1) {
                        entry.detail.apply(payload.data());
                        UNSAVED.add(payload.mapId());
                    } else {
                        entry.status = Status.REQUESTED;
                        request(payload.mapId(), entry.detail);
                    }
                } catch (IOException e) {
                    entry.status = Status.REQUESTED;
                    request(payload.mapId(), null);
                }
            }
            case UP_TO_DATE -> entry.status = entry.detail != null ? Status.READY : Status.UNAVAILABLE;
            case UNAVAILABLE -> markUnavailable(payload.mapId(), entry);
        }
    }

    private static void markUnavailable(int mapId, Entry entry) {
        entry.status = Status.UNAVAILABLE;
        entry.retryAt = System.currentTimeMillis() + RETRY_DELAY;
        entry.detail = null;
        UNSAVED.remove(mapId);
    }

    private static void request(int mapId, @Nullable MapDetail cached) {
        REQUESTS.add(new C2SRequestMapDetails.Entry(mapId, cached == null ? 0 : cached.nonce(), cached == null ? 0 : cached.revision()));
    }

    private static boolean checkConnection() {
        Minecraft mc = Minecraft.getInstance();
        Object current = mc.getConnection();
        if (current != connection) {
            flushUnsaved();
            connection = current;
            session++;
            ENTRIES.clear();
            REQUESTS.clear();
            UNSAVED.clear();
            LOADED.clear();
            cacheDir = current == null ? null : resolveCacheDir(mc);
        }
        return current != null;
    }

    private static void flushUnsaved() {
        for (int mapId : UNSAVED) {
            Entry entry = ENTRIES.get(mapId);
            if (entry != null && entry.detail != null) save(mapId, entry.detail.encodeFull());
        }
    }

    private static Path resolveCacheDir(Minecraft mc) {
        String key;
        IntegratedServer server = mc.getSingleplayerServer();
        ServerData serverData = mc.getCurrentServer();
        if (server != null) key = "sp_" + server.getWorldData().getLevelName();
        else if (serverData != null) key = "mp_" + serverData.ip;
        else key = "unknown";
        key = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        return mc.gameDirectory.toPath().resolve("mapstitch").resolve("map_cache").resolve(key);
    }

    private static void loadFromCache(int mapId) {
        Path dir = cacheDir;
        int currentSession = session;
        if (dir == null) {
            LOADED.add(new CacheResult(currentSession, mapId, null));
            return;
        }
        IO.execute(() -> {
            byte[] data = null;
            Path file = dir.resolve("map_" + mapId + ".bin");
            try {
                if (Files.isRegularFile(file)) data = Files.readAllBytes(file);
            } catch (IOException ignored) {
            }
            LOADED.add(new CacheResult(currentSession, mapId, data));
        });
    }

    private static void save(int mapId, byte[] data) {
        Path dir = cacheDir;
        if (dir == null) return;
        IO.execute(() -> {
            try {
                Files.createDirectories(dir);
                Path file = dir.resolve("map_" + mapId + ".bin");
                Path temp = dir.resolve("map_" + mapId + ".tmp");
                Files.write(temp, data);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                MapStitch.LOGGER.warn("Couldn't write map detail cache for map {}", mapId, e);
            }
        });
    }

    private enum Status {
        LOADING, REQUESTED, READY, UNAVAILABLE
    }

    private static class Entry {
        private Status status = Status.LOADING;
        private @Nullable MapDetail detail;
        private long retryAt;
    }

    private record CacheResult(int session, int mapId, @Nullable byte[] data) {}
}
