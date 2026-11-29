package me.pajic.mapstitch.recipe;

import me.pajic.mapstitch.component.ModDataComponents;
import me.pajic.mapstitch.item.ModItems;
import me.pajic.mapstitch.util.ModUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.NotNull;

//? >=26.1 {
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
*///?}

public class AtlasRecipe extends CustomRecipe {

    //? >=26.1 {
	public static final AtlasRecipe INSTANCE = new AtlasRecipe();
	public static final MapCodec<AtlasRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, AtlasRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    //?} else {
    /*public AtlasRecipe(CraftingBookCategory category) {
        super(category);
    }
    *///?}

	private static final ThreadLocal<Integer> MAP_SCALE = ThreadLocal.withInitial(() -> -1);

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
		MAP_SCALE.set(-1);
		if (input.size() == 2) {
			boolean hasBook = false;
			boolean hasMap = false;
			for (int i = 0; i < input.size(); i++) {
				ItemStack itemStack = input.getItem(i);
				if (!itemStack.isEmpty()) {
					if (itemStack.is(Items.BOOK)) {
						if (hasBook) return false;
						hasBook = true;
					} else if (itemStack.is(Items.FILLED_MAP)) {
						if (hasMap) return false;
						hasMap = true;
						MapItemSavedData data = MapItem.getSavedData(itemStack, level);
						if (data != null) MAP_SCALE.set((int) data.scale);
					}
				}
			}
			return hasBook && hasMap;
		}
		return false;
	}

	private static ItemStack findMap(CraftingInput input) {
		for (int i = 0; i < input.size(); i++) {
			ItemStack itemStack = input.getItem(i);
			if (itemStack.is(Items.FILLED_MAP)) return itemStack;
		}
		return ItemStack.EMPTY;
	}

	@Override @NotNull
	public ItemStack assemble(@NotNull CraftingInput input/*? <26.1 {*//*, @NotNull HolderLookup.Provider registries*//*?}*/) {
		ItemStack itemStack = ItemStack.EMPTY;
		ItemStack map = findMap(input).copyWithCount(1);
		int scale = MAP_SCALE.get();
		if (scale != -1 && !map.isEmpty()) {
			itemStack = new ItemStack(ModItems.ATLAS);
			itemStack.set(ModDataComponents.ATLAS_SCALE, scale);
			itemStack.set(ModDataComponents.ATLAS_FULLNESS, 1);
			BundleContents.Mutable contents = ModUtil.toMutable(
                    itemStack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)
            );
			contents.tryInsert(map);
			itemStack.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
		}
		return itemStack;
	}

    //? >=26.1 {
	@Override @NotNull
	public List<RecipeDisplay> display() {
		return List.of(new ShapelessCraftingRecipeDisplay(
				List.of(
						new SlotDisplay.ItemSlotDisplay(Items.BOOK),
						new SlotDisplay.ItemSlotDisplay(Items.FILLED_MAP)
				),
				new SlotDisplay.ItemSlotDisplay(ModItems.ATLAS),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
		));
	}

	@Override @NotNull
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(List.of(Ingredient.of(Items.BOOK), Ingredient.of(Items.FILLED_MAP)));
	}
    //?} else {
    /*@Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
    *///?}

	@Override
	public boolean isSpecial() {
		//? >=26.1 {
		return false;
		//?} else {
		/*return true;
		*///?}
	}

	@Override @NotNull
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return ModRecipes.ATLAS;
	}
}
