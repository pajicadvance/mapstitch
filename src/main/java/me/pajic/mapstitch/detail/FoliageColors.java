package me.pajic.mapstitch.detail;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import me.pajic.mapstitch.MapStitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//? >=26.1 {
import net.minecraft.core.component.DataComponents;
//?} else {
/*import net.minecraft.world.item.DyeItem;
*///?}

public class FoliageColors {

    private static final int[] DYE_RGB = {
            0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21
    };
    private static final Reference2IntMap<Block> COLORS = new Reference2IntOpenHashMap<>();
    private static @Nullable Object recipeToken;

    public static boolean isFoliage(BlockState state, BlockGetter level, BlockPos pos) {
        if (!state.getFluidState().isEmpty() || state.is(Blocks.SNOW) || state.is(BlockTags.CROPS)) return false;
        if (!state.getCollisionShape(level, pos).isEmpty()) return false;
        return state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE)
                || state.getMapColor(level, pos) == MapColor.PLANT;
    }

    public static boolean hasDyeColor(MinecraftServer server, Block block) {
        return colors(server).containsKey(block);
    }

    public static Map<String, Integer> export(MinecraftServer server) {
        Map<String, Integer> result = new HashMap<>();
        for (Reference2IntMap.Entry<Block> entry : colors(server).reference2IntEntrySet()) {
            result.put(BuiltInRegistries.BLOCK.getKey(entry.getKey()).toString(), entry.getIntValue());
        }
        return result;
    }

    private static Reference2IntMap<Block> colors(MinecraftServer server) {
        Object token = server.getRecipeManager();
        if (token != recipeToken) {
            recipeToken = token;
            rebuild(server);
        }
        return COLORS;
    }

    private static void rebuild(MinecraftServer server) {
        COLORS.clear();
        for (Block block : BuiltInRegistries.BLOCK) {
            Item item = block.asItem();
            if (item == Items.AIR || !isFoliage(block.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
            try {
                CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(item)));
                Optional<RecipeHolder<CraftingRecipe>> recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, server.overworld());
                if (recipe.isEmpty()) continue;
                //? >=26.1 {
                ItemStack result = recipe.get().value().assemble(input);
                DyeColor dye = result.get(DataComponents.DYE);
                //?} else {
                /*ItemStack result = recipe.get().value().assemble(input, server.registryAccess());
                DyeColor dye = result.getItem() instanceof DyeItem dyeItem ? dyeItem.getDyeColor() : null;
                *///?}
                if (dye != null && dye.getId() >= 0 && dye.getId() < DYE_RGB.length) COLORS.put(block, 0xFF000000 | DYE_RGB[dye.getId()]);
            } catch (Exception e) {
                MapStitch.LOGGER.debug("Couldn't check dye recipe for {}", block, e);
            }
        }
    }
}
