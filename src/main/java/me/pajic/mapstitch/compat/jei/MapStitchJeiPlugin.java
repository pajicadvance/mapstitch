package me.pajic.mapstitch.compat.jei;

import dev.kikugie.fletching_table.annotation.fabric.Entrypoint;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.item.ModItems;
import me.pajic.mapstitch.recipe.AtlasPinBulkDyeRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

//? >=26.1 {
import me.pajic.mapstitch.recipe.AtlasRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
//?} else {
/*import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
*///?}

@JeiPlugin
@Entrypoint("jei_mod_plugin")
public class MapStitchJeiPlugin implements IModPlugin {

    @Override
    public @NotNull Identifier getPluginUid() {
        return MapStitch.id("jei");
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        ItemStack pin = new ItemStack(ModItems.ATLAS_PIN);
        //? >=26.1 {
        recipes.add(holder("atlas", AtlasRecipe.INSTANCE));
        for (DyeColor color : DyeColor.values()) {
            AtlasPinBulkDyeRecipe recipe = AtlasPinBulkDyeRecipe.example(List.of(pin.copy(), pin.copy(), new ItemStack(dye(color))), level);
            if (recipe != null) recipes.add(holder("atlas_pin_bulk_dye/" + color.getSerializedName(), recipe));
        }
        //?} else {
        /*recipes.add(holder("atlas", new ShapelessRecipe(
                "", CraftingBookCategory.MISC, new ItemStack(ModItems.ATLAS),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.BOOK), Ingredient.of(Items.FILLED_MAP))
        )));
        AtlasPinBulkDyeRecipe dyeRecipe = new AtlasPinBulkDyeRecipe(CraftingBookCategory.MISC);
        for (DyeColor color : DyeColor.values()) {
            List<ItemStack> inputs = List.of(pin.copy(), pin.copy(), new ItemStack(dye(color)));
            CraftingInput input = CraftingInput.of(inputs.size(), 1, inputs);
            if (!dyeRecipe.matches(input, level)) continue;
            ItemStack output = dyeRecipe.assemble(input, level.registryAccess());
            if (output.isEmpty()) continue;
            NonNullList<Ingredient> ingredients = NonNullList.create();
            inputs.forEach(stack -> ingredients.add(Ingredient.of(stack)));
            recipes.add(holder("atlas_pin_bulk_dye/" + color.getSerializedName(), new ShapelessRecipe("", CraftingBookCategory.MISC, output, ingredients)));
        }
        *///?}
        registration.addRecipes(RecipeTypes.CRAFTING, recipes);
    }

    private static Item dye(DyeColor color) {
        //? >=26.1 {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getSerializedName() + "_dye"));
        //?} else {
        /*return BuiltInRegistries.ITEM.get(Identifier.withDefaultNamespace(color.getSerializedName() + "_dye"));
        *///?}
    }

    private static RecipeHolder<CraftingRecipe> holder(String path, CraftingRecipe recipe) {
        //? >=26.1 {
        return new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, MapStitch.id("jei/" + path)), recipe);
        //?} else {
        /*return new RecipeHolder<>(MapStitch.id("jei/" + path), recipe);
        *///?}
    }
}
