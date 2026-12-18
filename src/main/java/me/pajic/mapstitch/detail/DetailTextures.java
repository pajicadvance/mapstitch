package me.pajic.mapstitch.detail;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.MapStitchClient;
import me.pajic.mapstitch.util.ModUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

//? >26.3 {
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//?} else {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}

public class DetailTextures {

    private static final int MAX_TEXTURES = 768;
    private static final long BUILD_BUDGET_NANOS = 4_000_000;
    private static final int LIGHT_STEPS = 12;
    private static final int TINT_RADIUS = 3;
    private static final int EXTENDED_SIZE = MapDetail.BIOME_SIZE + 2 * TINT_RADIUS;
    private static final Map<BlockState, int[]> TINT_GRIDS = new IdentityHashMap<>();
    private static final Map<MapPosition, Integer> POSITIONS = new HashMap<>();
    private static final Int2ObjectMap<MapPosition> CENTERS = new Int2ObjectOpenHashMap<>();
    private static final MapDetail[] NEIGHBORS = new MapDetail[9];
    private static final Long2ObjectMap<Entry> ENTRIES = new Long2ObjectOpenHashMap<>();
    private static final int[] PIXELS = new int[MapDetail.PIXELS];
    public static @Nullable Identifier override;
    public static Location location = Location.HAND;
    private static @Nullable Object connection;
    private static long budgetStart;
    private static long budgetUsed;
    private static long useCounter;

    @Nullable
    public static Identifier get(Minecraft mc, MapId id, MapItemSavedData data, Location location) {
        if (!MapStitchClient.CONFIG.rendering.detailed.get() || !location.enabled()) return null;
        boolean world = location.world;
        syncConnection(mc);
        MapDetail detail = ClientMapDetails.get(id.id());
        if (detail == null) return null;
        BlockAppearance.validate(mc);
        long key = (long) id.id() << 1 | (world ? 1 : 0);
        Entry entry = ENTRIES.get(key);
        boolean shading = MapStitchClient.CONFIG.rendering.heightShading.get();
        int light = world ? 0 : lightStep(mc);
        int neighbors = neighborHash(id.id());
        boolean stale = entry == null || entry.detail != detail || entry.counter != detail.changeCounter()
                || entry.light != light || entry.shading != shading || entry.appearance != BlockAppearance.generation()
                || entry.neighbors != neighbors;
        if (stale && hasBudget()) {
            if (entry == null) {
                if (ENTRIES.size() >= MAX_TEXTURES) evict(mc);
                entry = create(mc, key, id.id(), world);
            }
            long start = System.nanoTime();
            build(mc, entry, id.id(), detail, data, light, shading);
            entry.neighbors = neighbors;
            budgetUsed += System.nanoTime() - start;
        }
        if (entry == null || entry.counter == -1) return null;
        entry.lastUsed = ++useCounter;
        return entry.location;
    }

    private static boolean hasBudget() {
        long now = System.nanoTime();
        if (now - budgetStart > 16_000_000) {
            budgetStart = now;
            budgetUsed = 0;
        }
        return budgetUsed < BUILD_BUDGET_NANOS;
    }

    private static Entry create(Minecraft mc, long key, int mapId, boolean world) {
        Identifier location = MapStitch.id("detail_map/" + mapId + (world ? "_world" : ""));
        Entry entry = new Entry(location, new MapTexture(mc, location, mapId));
        ENTRIES.put(key, entry);
        return entry;
    }

    private static void evict(Minecraft mc) {
        long oldestId = 0;
        long oldest = Long.MAX_VALUE;
        for (Long2ObjectMap.Entry<Entry> e : ENTRIES.long2ObjectEntrySet()) {
            if (e.getValue().lastUsed < oldest) {
                oldest = e.getValue().lastUsed;
                oldestId = e.getLongKey();
            }
        }
        Entry removed = ENTRIES.remove(oldestId);
        if (removed != null) removed.texture.close(mc, removed.location);
    }

    public static void releaseAll(Minecraft mc) {
        POSITIONS.clear();
        CENTERS.clear();
        Iterator<Entry> iterator = ENTRIES.values().iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            entry.texture.close(mc, entry.location);
            iterator.remove();
        }
    }

    private static void syncConnection(Minecraft mc) {
        if (mc.getConnection() != connection) {
            releaseAll(mc);
            connection = mc.getConnection();
        }
    }

    public static void setCenter(Minecraft mc, MapId id, MapItemSavedData data, Vector2i center) {
        syncConnection(mc);
        Vector2i aligned = ModUtil.alignMapCenter(center, data.scale);
        MapPosition position = new MapPosition(data.dimension, data.scale, aligned.x, aligned.y);
        MapPosition old = CENTERS.put(id.id(), position);
        if (old != null && !old.equals(position) && Integer.valueOf(id.id()).equals(POSITIONS.get(old))) POSITIONS.remove(old);
        POSITIONS.put(position, id.id());
    }

    @Nullable
    private static MapDetail neighbor(int id, int dx, int dz) {
        MapPosition position = CENTERS.get(id);
        if (position == null) return null;
        Integer neighborId = POSITIONS.get(position.offset(dx, dz));
        return neighborId == null ? null : ClientMapDetails.get(neighborId);
    }

    private static int neighborHash(int id) {
        int hash = 1;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dz == 0) continue;
                MapDetail detail = neighbor(id, dx, dz);
                hash = hash * 31 + (detail == null ? 0 : System.identityHashCode(detail) * 31 + detail.biomeCounter());
            }
        }
        return hash;
    }

    private static int lightStep(Minecraft mc) {
        if (!MapStitchClient.CONFIG.rendering.daylightCycle.get() || mc.level == null || !mc.level.dimensionType().hasSkyLight()) return 0;
        //~ if <26.1 'getOverworldClockTime()' -> 'getDayTime()'
        long time = mc.level.getOverworldClockTime();
        int t = (int) Math.floorMod(time, 24000L);
        float darkness;
        if (t < 12000) darkness = 0;
        else if (t < 13800) darkness = (t - 12000) / 1800.0F;
        else if (t < 22200) darkness = 1;
        else darkness = 1 - (t - 22200) / 1800.0F;
        darkness = darkness * darkness * (3 - 2 * darkness);
        return Math.round(darkness * LIGHT_STEPS);
    }

    private static void build(Minecraft mc, Entry entry, int mapId, MapDetail detail, MapItemSavedData data, int lightStep, boolean shading) {
        float darkness = lightStep / (float) LIGHT_STEPS;
        int blocksPerPixel = 1 << data.scale;
        MapPosition position = CENTERS.get(mapId);
        int originX = (position == null ? data.centerX : position.x()) - 64 * blocksPerPixel;
        int originZ = (position == null ? data.centerZ : position.z()) - 64 * blocksPerPixel;
        TINT_GRIDS.clear();
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                NEIGHBORS[dx + 1 + (dz + 1) * 3] = dx == 0 && dz == 0 ? detail : neighbor(mapId, dx, dz);
            }
        }
        for (int y = 0; y < MapDetail.SIZE; y++) {
            for (int x = 0; x < MapDetail.SIZE; x++) {
                int i = x + y * MapDetail.SIZE;
                int color;
                int light = 0;
                BlockState state = detail.isKnown(x, y) ? BlockAppearance.state(detail.block(x, y)) : null;
                if (state == null) {
                    color = vanillaColor(data.colors[i]);
                    if (color == 0) {
                        PIXELS[i] = 0;
                        continue;
                    }
                } else {
                    color = BlockAppearance.baseColor(mc, state);
                    if (BlockAppearance.isTinted(mc, state)) {
                        color = multiply(color, blendedTint(mc, detail, state, x, y, originX, originZ, blocksPerPixel));
                    }
                    if (shading) color = shade(color, detail, x, y, blocksPerPixel);
                    light = detail.light(x, y);
                }
                if (darkness > 0) color = applyDaylight(color, darkness, light);
                PIXELS[i] = color;
            }
        }
        for (int y = 0; y < MapDetail.SIZE; y++) {
            for (int x = 0; x < MapDetail.SIZE; x++) {
                entry.texture.setPixel(x, y, PIXELS[x + y * MapDetail.SIZE]);
            }
        }
        TINT_GRIDS.clear();
        Arrays.fill(NEIGHBORS, null);
        entry.texture.upload();
        entry.detail = detail;
        entry.counter = detail.changeCounter();
        entry.light = lightStep;
        entry.shading = shading;
        entry.appearance = BlockAppearance.generation();
    }

    private static int vanillaColor(byte packed) {
        if ((packed & 0xFF) < 4) return 0;
        //? >=26.1 {
        return MapColor.getColorFromPackedId(packed);
        //?} else {
        /*int abgr = MapColor.getColorFromPackedId(packed);
        return abgr & 0xFF00FF00 | (abgr >> 16 & 0xFF) | (abgr & 0xFF) << 16;
        *///?}
    }

    private static int blendedTint(Minecraft mc, MapDetail detail, BlockState state, int x, int y, int originX, int originZ, int blocksPerPixel) {
        int[] grid = TINT_GRIDS.get(state);
        if (grid == null) {
            grid = tintGrid(mc, state, originX, originZ, blocksPerPixel);
            TINT_GRIDS.put(state, grid);
        }
        float fx = Math.clamp((x - 1) / 4.0F, 0, MapDetail.BIOME_SIZE - 1);
        float fy = Math.clamp((y - 1) / 4.0F, 0, MapDetail.BIOME_SIZE - 1);
        int x0 = Math.min((int) fx, MapDetail.BIOME_SIZE - 2);
        int y0 = Math.min((int) fy, MapDetail.BIOME_SIZE - 2);
        float tx = fx - x0, ty = fy - y0;
        int c00 = grid[x0 + y0 * MapDetail.BIOME_SIZE];
        int c10 = grid[x0 + 1 + y0 * MapDetail.BIOME_SIZE];
        int c01 = grid[x0 + (y0 + 1) * MapDetail.BIOME_SIZE];
        int c11 = grid[x0 + 1 + (y0 + 1) * MapDetail.BIOME_SIZE];
        int r = bilerp(c00 >> 16 & 0xFF, c10 >> 16 & 0xFF, c01 >> 16 & 0xFF, c11 >> 16 & 0xFF, tx, ty);
        int g = bilerp(c00 >> 8 & 0xFF, c10 >> 8 & 0xFF, c01 >> 8 & 0xFF, c11 >> 8 & 0xFF, tx, ty);
        int b = bilerp(c00 & 0xFF, c10 & 0xFF, c01 & 0xFF, c11 & 0xFF, tx, ty);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int bilerp(int c00, int c10, int c01, int c11, float tx, float ty) {
        float top = c00 + (c10 - c00) * tx;
        float bottom = c01 + (c11 - c01) * tx;
        return Math.clamp(Math.round(top + (bottom - top) * ty), 0, 255);
    }

    private static int[] tintGrid(Minecraft mc, BlockState state, int originX, int originZ, int blocksPerPixel) {
        int size = MapDetail.BIOME_SIZE;
        int[] raw = new int[EXTENDED_SIZE * EXTENDED_SIZE];
        boolean[] present = new boolean[EXTENDED_SIZE * EXTENDED_SIZE];
        for (int ey = 0; ey < EXTENDED_SIZE; ey++) {
            for (int ex = 0; ex < EXTENDED_SIZE; ex++) {
                int cx = ex - TINT_RADIUS, cy = ey - TINT_RADIUS;
                int mx = Math.floorDiv(cx, size), my = Math.floorDiv(cy, size);
                MapDetail source = NEIGHBORS[mx + 1 + (my + 1) * 3];
                if (source == null) continue;
                Biome biome = BlockAppearance.biome(mc, source.biomeCell(cx - mx * size, cy - my * size));
                if (biome == null) continue;
                int sx = cx * 4 + 1, sy = cy * 4 + 1;
                raw[ex + ey * EXTENDED_SIZE] = BlockAppearance.tint(mc, state, biome, originX + sx * blocksPerPixel, originZ + sy * blocksPerPixel);
                present[ex + ey * EXTENDED_SIZE] = true;
            }
        }
        int fallback = BlockAppearance.tint(mc, state, BlockAppearance.biome(mc, "minecraft:plains"), originX, originZ);
        int[] grid = new int[MapDetail.BIOME_CELLS];
        for (int cy = 0; cy < size; cy++) {
            for (int cx = 0; cx < size; cx++) {
                int r = 0, g = 0, b = 0, n = 0;
                for (int ey = cy; ey <= cy + 2 * TINT_RADIUS; ey++) {
                    for (int ex = cx; ex <= cx + 2 * TINT_RADIUS; ex++) {
                        int e = ex + ey * EXTENDED_SIZE;
                        if (!present[e]) continue;
                        int tint = raw[e];
                        r += tint >> 16 & 0xFF;
                        g += tint >> 8 & 0xFF;
                        b += tint & 0xFF;
                        n++;
                    }
                }
                grid[cx + cy * size] = n == 0 ? fallback : 0xFF000000 | (r / n) << 16 | (g / n) << 8 | (b / n);
            }
        }
        return grid;
    }

    private static int shade(int color, MapDetail detail, int x, int y, int blocksPerPixel) {
        int depth = detail.waterDepth(x, y);
        float factor;
        if (depth > 0) {
            factor = 1.08F - Math.min(depth, 20) * 0.025F;
        } else {
            int h = detail.height(x, y);
            int hn = y > 0 && detail.isKnown(x, y - 1) ? detail.height(x, y - 1) : h;
            int hw = x > 0 && detail.isKnown(x - 1, y) ? detail.height(x - 1, y) : h;
            float slope = ((h - hn) + (h - hw)) * 0.5F / blocksPerPixel;
            factor = 1 + Math.clamp(slope * 0.22F, -0.3F, 0.25F);
        }
        return scale(color, factor, factor, factor);
    }

    private static int applyDaylight(int color, float darkness, int light) {
        float lit = light / 15.0F;
        float base = 1 - darkness * (1 - (0.28F + 0.72F * lit * lit));
        float warm = darkness * lit;
        return scale(color, base, base * (1 - 0.06F * warm), base * (1 - 0.22F * warm));
    }

    private static int multiply(int color, int tint) {
        int r = (color >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255;
        int g = (color >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255;
        int b = (color & 0xFF) * (tint & 0xFF) / 255;
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int scale(int color, float fr, float fg, float fb) {
        int r = Math.clamp((int) ((color >> 16 & 0xFF) * fr), 0, 255);
        int g = Math.clamp((int) ((color >> 8 & 0xFF) * fg), 0, 255);
        int b = Math.clamp((int) ((color & 0xFF) * fb), 0, 255);
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static class Entry {
        private final Identifier location;
        private final MapTexture texture;
        private @Nullable MapDetail detail;
        private int counter = -1;
        private int light = -1;
        private boolean shading;
        private int appearance = -1;
        private int neighbors;
        private long lastUsed;

        private Entry(Identifier location, MapTexture texture) {
            this.location = location;
            this.texture = texture;
        }
    }

    public enum Location {
        WORLD_MAP(false),
        MINIMAP(false),
        HAND(true),
        ITEM_FRAME(true),
        NONE(false);

        private final boolean world;

        Location(boolean world) {
            this.world = world;
        }

        private boolean enabled() {
            return switch (this) {
                case WORLD_MAP -> MapStitchClient.CONFIG.rendering.worldMap.get();
                case MINIMAP -> MapStitchClient.CONFIG.rendering.minimap.get();
                case HAND -> MapStitchClient.CONFIG.rendering.heldMaps.get();
                case ITEM_FRAME -> MapStitchClient.CONFIG.rendering.itemFrames.get();
                case NONE -> false;
            };
        }
    }

    private record MapPosition(Object dimension, int scale, int x, int z) {
        private MapPosition offset(int dx, int dz) {
            int span = 128 << scale;
            return new MapPosition(dimension, scale, x + dx * span, z + dz * span);
        }
    }

    private static class MapTexture {
        //? >26.3 {
        private final NativeImage image = new NativeImage(MapDetail.SIZE, MapDetail.SIZE, true);
        private final TextureResources resources;
        //?} else {
        /*private final DynamicTexture texture;
        *///?}

        private MapTexture(Minecraft mc, Identifier location, int mapId) {
            //? >26.3 {
            resources = TextureResources.from2dImage(() -> "MapStitch detail map " + mapId, image);
            mc.getTextureManager().registerProvider(location, new ExternalTextureProvider(resources));
            //?} else if >=26.1 {
            /*texture = new DynamicTexture(() -> "MapStitch detail map " + mapId, MapDetail.SIZE, MapDetail.SIZE, true);
            mc.getTextureManager().register(location, texture);
            *///?} else {
            /*texture = new DynamicTexture(MapDetail.SIZE, MapDetail.SIZE, true);
            mc.getTextureManager().register(location, texture);
            *///?}
        }

        private void setPixel(int x, int y, int argb) {
            //? >26.3 {
            image.setPixel(x, y, argb);
            //?} else if >=26.1 {
            /*texture.getPixels().setPixel(x, y, argb);
            *///?} else {
            /*texture.getPixels().setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16);
            *///?}
        }

        private void upload() {
            //? >26.3 {
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
            //?} else {
            /*texture.upload();
            *///?}
        }

        private void close(Minecraft mc, Identifier location) {
            mc.getTextureManager().release(location);
            //? >26.3 {
            resources.close();
            image.close();
            //?}
        }
    }
}
