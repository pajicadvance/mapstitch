package me.pajic.mapstitch.detail;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntLinkedOpenHashMap;
import me.pajic.mapstitch.extension.MapItemSavedDataExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class MapDetailRecorder {

    private static final int MAX_SAMPLES = 256;
    private static final Block[] BLOCKS = new Block[MAX_SAMPLES];
    private static final Object[] KEYS = new Object[MAX_SAMPLES];
    private static final Object2IntLinkedOpenHashMap<Object> KEY_COUNTS = new Object2IntLinkedOpenHashMap<>();
    private static final Reference2IntLinkedOpenHashMap<Block> BLOCK_COUNTS = new Reference2IntLinkedOpenHashMap<>();
    private static boolean active;
    private static int samples;
    private static final BlockPos.MutableBlockPos GROUND = new BlockPos.MutableBlockPos();
    private static long heightSum;
    private static int waterDepth;
    private static int maxLight;
    private static int firstX, firstY, firstZ;

    public static void beginPixel() {
        active = MapDetailSync.enabled();
        samples = 0;
        heightSum = 0;
        waterDepth = 0;
        maxLight = 0;
    }

    public static void countWater() {
        if (active) waterDepth++;
    }

    public static void sample(Level level, BlockState state, BlockPos pos, Object colorKey) {
        if (!active || samples >= MAX_SAMPLES) return;
        if (samples == 0) {
            firstX = pos.getX();
            firstY = pos.getY();
            firstZ = pos.getZ();
        }
        maxLight = Math.max(maxLight, level.getBrightness(LightLayer.BLOCK, pos.above()));
        if (level instanceof ServerLevel serverLevel && FoliageColors.isFoliage(state, level, pos)
                && !FoliageColors.hasDyeColor(serverLevel.getServer(), state.getBlock())) {
            GROUND.set(pos);
            //~ if <26.1 'getMinY()' -> 'getMinBuildHeight()'
            while (GROUND.getY() > level.getMinY()) {
                GROUND.move(Direction.DOWN);
                state = level.getBlockState(GROUND);
                if (!FoliageColors.isFoliage(state, level, GROUND)) break;
            }
            colorKey = state.getMapColor(level, GROUND);
            pos = GROUND;
        }
        BLOCKS[samples] = state.getBlock();
        KEYS[samples] = colorKey;
        samples++;
        heightSum += pos.getY();
    }

    public static void endPixel(Level level, MapItemSavedData data, int x, int y) {
        if (samples == 0 || x < 0 || y < 0 || x >= MapDetail.SIZE || y >= MapDetail.SIZE) return;
        Block block = mostCommonBlock();
        MapDetail detail = ((MapItemSavedDataExtension) data).mapstitch$getOrCreateDetail();
        boolean changed = detail.setPixel(
                x, y,
                BuiltInRegistries.BLOCK.getKey(block).toString(),
                Math.round((float) heightSum / samples),
                waterDepth / samples,
                maxLight
        );
        if ((x & 3) == 1 && (y & 3) == 1) {
            String biome = level.getBiome(new BlockPos(firstX, firstY, firstZ)).unwrapKey()
                    .map(key -> key.identifier().toString())
                    .orElse(null);
            if (biome != null) changed |= detail.setBiome(x, y, biome);
        }
        if (changed) {
            data.setDirty();
            MapDetailSync.markDirty(data);
        }
        samples = 0;
    }

    private static Block mostCommonBlock() {
        if (samples == 1) return BLOCKS[0];
        KEY_COUNTS.clear();
        for (int i = 0; i < samples; i++) KEY_COUNTS.addTo(KEYS[i], 1);
        Object winner = KEYS[0];
        int best = 0;
        for (Object2IntMap.Entry<Object> entry : KEY_COUNTS.object2IntEntrySet()) {
            if (entry.getIntValue() > best) {
                best = entry.getIntValue();
                winner = entry.getKey();
            }
        }
        BLOCK_COUNTS.clear();
        for (int i = 0; i < samples; i++) if (KEYS[i].equals(winner)) BLOCK_COUNTS.addTo(BLOCKS[i], 1);
        Block result = BLOCKS[0];
        best = 0;
        for (Reference2IntLinkedOpenHashMap.Entry<Block> entry : BLOCK_COUNTS.reference2IntEntrySet()) {
            if (entry.getIntValue() > best) {
                best = entry.getIntValue();
                result = entry.getKey();
            }
        }
        return result;
    }
}
