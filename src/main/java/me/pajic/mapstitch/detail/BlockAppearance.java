package me.pajic.mapstitch.detail;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import me.pajic.mapstitch.MapStitch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//? >=26.1 {
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
//?} else {
/*import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.BlockAndTintGetter;
*///?}

public class BlockAppearance {

    private static final int NO_TINT = -1;
    private static final int WATER_TINT = -2;
    private static final Map<Block, Info> INFO = new Object2ObjectOpenHashMap<>();
    private static final Object2IntOpenHashMap<Identifier> TEXTURE_COLORS = new Object2IntOpenHashMap<>();
    private static final Map<Block, Integer> DYE_COLORS = new Object2ObjectOpenHashMap<>();
    private static final Map<String, BlockState> STATES = new Object2ObjectOpenHashMap<>();
    private static final Map<String, Biome> BIOMES = new Object2ObjectOpenHashMap<>();
    private static final Map<TintKey, Integer> TINTS = new Object2ObjectOpenHashMap<>();
    private static final TintGetter GETTER = new TintGetter();
    private static @Nullable Object reloadToken;
    private static @Nullable Object levelToken;
    private static int generation;

    public static int generation() {
        return generation;
    }

    public static void validate(Minecraft mc) {
        Object token = reloadToken(mc);
        if (token != reloadToken) {
            reloadToken = token;
            INFO.clear();
            TEXTURE_COLORS.clear();
            TINTS.clear();
            generation++;
        }
        if (mc.level != levelToken) {
            levelToken = mc.level;
            BIOMES.clear();
            TINTS.clear();
            generation++;
        }
    }

    public static void invalidateTints() {
        TINTS.clear();
        generation++;
    }

    public static BlockState state(String blockId) {
        BlockState cached = STATES.get(blockId);
        if (cached != null || STATES.containsKey(blockId)) return cached;
        Identifier id = Identifier.tryParse(blockId);
        BlockState state = null;
        if (id != null) {
            state = BuiltInRegistries.BLOCK.getOptional(id).map(Block::defaultBlockState).orElse(null);
            if (state != null && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        }
        STATES.put(blockId, state);
        return state;
    }

    @Nullable
    public static Biome biome(Minecraft mc, @Nullable String biomeId) {
        if (biomeId == null || mc.level == null) return null;
        Biome cached = BIOMES.get(biomeId);
        if (cached != null || BIOMES.containsKey(biomeId)) return cached;
        Identifier id = Identifier.tryParse(biomeId);
        Biome biome = null;
        if (id != null) {
            //? >=26.1 {
            biome = mc.level.registryAccess().lookupOrThrow(Registries.BIOME).getValue(id);
            //?} else {
            /*biome = mc.level.registryAccess().registryOrThrow(Registries.BIOME).get(id);
            *///?}
        }
        BIOMES.put(biomeId, biome);
        return biome;
    }

    public static void setDyeColors(Map<String, Integer> colors) {
        DYE_COLORS.clear();
        colors.forEach((blockId, color) -> {
            Identifier id = Identifier.tryParse(blockId);
            if (id != null) BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> DYE_COLORS.put(block, color));
        });
        generation++;
    }

    public static int baseColor(Minecraft mc, BlockState state) {
        Integer dye = DYE_COLORS.get(state.getBlock());
        if (dye != null) return dye;
        return info(mc, state).color;
    }

    public static boolean isTinted(Minecraft mc, BlockState state) {
        if (DYE_COLORS.containsKey(state.getBlock())) return false;
        return info(mc, state).tintIndex != NO_TINT;
    }

    public static int tint(Minecraft mc, BlockState state, @Nullable Biome biome, int x, int z) {
        Info info = info(mc, state);
        if (info.tintIndex == NO_TINT || biome == null) return -1;
        if (info.tintIndex == WATER_TINT) return 0xFF000000 | BiomeColors.WATER_COLOR_RESOLVER.getColor(biome, x, z);
        TintKey key = new TintKey(state, biome);
        Integer cached = TINTS.get(key);
        if (cached != null) return cached;
        int tint;
        try {
            GETTER.set(state, biome, x, z);
            tint = computeTint(mc, state, info.tintIndex, GETTER.proxy, new BlockPos(x, 64, z));
        } catch (Throwable e) {
            tint = -1;
        }
        TINTS.put(key, tint);
        return tint;
    }

    private static Info info(Minecraft mc, BlockState state) {
        Info info = INFO.get(state.getBlock());
        if (info != null) return info;
        info = computeInfo(mc, state);
        INFO.put(state.getBlock(), info);
        return info;
    }

    private static Info computeInfo(Minecraft mc, BlockState state) {
        try {
            Face face = topFace(mc, state);
            int color = textureColor(mc, face.sprite.contents().name());
            if (color != 0) return new Info(color, face.tintIndex);
        } catch (Throwable e) {
            MapStitch.LOGGER.debug("Couldn't resolve map color for {}", state, e);
        }
        return new Info(mapColor(state), NO_TINT);
    }

    private static int mapColor(BlockState state) {
        return 0xFF000000 | state.getBlock().defaultMapColor().col;
    }

    private static Face topFace(Minecraft mc, BlockState state) {
        RandomSource random = RandomSource.create(42);
        //? >=26.1 {
        BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(random, parts);
        BakedQuad best = null;
        float bestY = Float.NEGATIVE_INFINITY;
        BakedQuad any = null;
        for (BlockStateModelPart part : parts) {
            List<BakedQuad> quads = new ArrayList<>(part.getQuads(Direction.UP));
            for (BakedQuad quad : part.getQuads(null)) {
                if (quad.direction() == Direction.UP) quads.add(quad);
                else if (any == null) any = quad;
            }
            for (BakedQuad quad : quads) {
                float y = quad.position0().y();
                if (y > bestY) {
                    best = quad;
                    bestY = y;
                }
            }
            if (any == null) {
                for (Direction direction : Direction.values()) {
                    List<BakedQuad> sideQuads = part.getQuads(direction);
                    if (!sideQuads.isEmpty()) {
                        any = sideQuads.getFirst();
                        break;
                    }
                }
            }
        }
        if (best == null) best = any;
        if (best != null) return new Face(best.materialInfo().sprite(), best.materialInfo().tintIndex());
        return new Face(model.particleMaterial().sprite(), fluidTint(state));
        //?} else {
        /*BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, Direction.UP, random));
        for (BakedQuad quad : model.getQuads(state, null, random)) if (quad.getDirection() == Direction.UP) quads.add(quad);
        if (quads.isEmpty()) quads.addAll(model.getQuads(state, null, random));
        if (quads.isEmpty()) {
            for (Direction direction : Direction.values()) {
                quads.addAll(model.getQuads(state, direction, random));
                if (!quads.isEmpty()) break;
            }
        }
        if (!quads.isEmpty()) {
            BakedQuad quad = quads.getFirst();
            return new Face(quad.getSprite(), quad.getTintIndex());
        }
        return new Face(model.getParticleIcon(), fluidTint(state));
        *///?}
    }

    @SuppressWarnings("deprecation")
    private static int fluidTint(BlockState state) {
        if (state.getFluidState().is(FluidTags.WATER)) return WATER_TINT;
        return state.getFluidState().isEmpty() ? NO_TINT : 0;
    }

    private static int computeTint(Minecraft mc, BlockState state, int tintIndex, BlockAndTintGetter level, BlockPos pos) {
        //? >=26.1 {
        BlockTintSource source = mc.getBlockColors().getTintSource(state, tintIndex);
        return source == null ? -1 : source.colorInWorld(state, level, pos);
        //?} else {
        /*return mc.getBlockColors().getColor(state, level, pos, tintIndex);
        *///?}
    }

    private static int textureColor(Minecraft mc, Identifier sprite) {
        if (TEXTURE_COLORS.containsKey(sprite)) return TEXTURE_COLORS.getInt(sprite);
        int color = 0;
        Identifier file = Identifier.fromNamespaceAndPath(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
        Optional<Resource> resource = mc.getResourceManager().getResource(file);
        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
                int size = Math.min(image.getWidth(), image.getHeight());
                long r = 0, g = 0, b = 0, weight = 0;
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        //? >=26.1 {
                        int argb = image.getPixel(x, y);
                        int a = argb >>> 24, pr = argb >> 16 & 0xFF, pg = argb >> 8 & 0xFF, pb = argb & 0xFF;
                        //?} else {
                        /*int abgr = image.getPixelRGBA(x, y);
                        int a = abgr >>> 24, pr = abgr & 0xFF, pg = abgr >> 8 & 0xFF, pb = abgr >> 16 & 0xFF;
                        *///?}
                        if (a == 0) continue;
                        r += (long) pr * a;
                        g += (long) pg * a;
                        b += (long) pb * a;
                        weight += a;
                    }
                }
                if (weight > 0) color = 0xFF000000 | (int) (r / weight) << 16 | (int) (g / weight) << 8 | (int) (b / weight);
            } catch (Exception e) {
                MapStitch.LOGGER.debug("Couldn't read texture {}", file, e);
            }
        }
        TEXTURE_COLORS.put(sprite, color);
        return color;
    }

    private static Object reloadToken(Minecraft mc) {
        //? >=26.1 {
        return mc.getModelManager().getBlockStateModelSet();
        //?} else {
        /*return mc.getModelManager().getMissingModel();
        *///?}
    }

    private record Info(int color, int tintIndex) {}

    private record Face(TextureAtlasSprite sprite, int tintIndex) {}

    private record TintKey(BlockState state, Biome biome) {}

    private static class TintGetter implements InvocationHandler {

        private final BlockAndTintGetter proxy = (BlockAndTintGetter) Proxy.newProxyInstance(
                BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class}, this
        );
        private BlockState state = Blocks.AIR.defaultBlockState();
        private @Nullable Biome biome;
        private int x, z;

        void set(BlockState state, Biome biome, int x, int z) {
            this.state = state;
            this.biome = biome;
            this.x = x;
            this.z = z;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Class<?> type = method.getReturnType();
            Class<?>[] params = method.getParameterTypes();
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "MapStitchTintGetter";
                };
            }
            if (type == int.class && params.length == 2 && params[0] == BlockPos.class && params[1] == ColorResolver.class) {
                return biome == null ? -1 : ((ColorResolver) args[1]).getColor(biome, x, z);
            }
            if (type == int.class && params.length == 2 && params[0] == LightLayer.class) return 15;
            if (type == int.class && params.length == 2 && params[0] == BlockPos.class && params[1] == int.class) return 15;
            if (type == BlockState.class && params.length == 1 && params[0] == BlockPos.class) {
                BlockPos pos = (BlockPos) args[0];
                return pos.getX() == x && pos.getZ() == z ? state : Blocks.AIR.defaultBlockState();
            }
            if (type == FluidState.class && params.length == 1 && params[0] == BlockPos.class) {
                BlockPos pos = (BlockPos) args[0];
                return pos.getX() == x && pos.getZ() == z ? state.getFluidState() : Blocks.AIR.defaultBlockState().getFluidState();
            }
            if (type == BlockEntity.class) return null;
            if (type == float.class) return 1.0F;
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            if (type == int.class) return method.getName().equals("getHeight") ? 384 : method.getName().startsWith("getMin") ? -64 : 0;
            if (type == boolean.class) return false;
            if (type == long.class) return 0L;
            if (type == double.class) return 0.0;
            return null;
        }
    }
}
