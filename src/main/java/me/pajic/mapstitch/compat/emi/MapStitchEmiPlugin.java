package me.pajic.mapstitch.compat.emi;

//? <26.1 {

/*import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.kikugie.fletching_table.annotation.fabric.Entrypoint;
import me.pajic.mapstitch.compat.ExampleRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

@EmiEntrypoint
@Entrypoint("emi")
public class MapStitchEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        for (RecipeHolder<CraftingRecipe> holder : ExampleRecipes.create(level, "emi")) {
            CraftingRecipe recipe = holder.value();
            registry.addRecipe(new EmiCraftingRecipe(
                    recipe.getIngredients().stream().map(EmiIngredient::of).toList(),
                    EmiStack.of(recipe.getResultItem(level.registryAccess())),
                    holder.id(),
                    true
            ));
        }
    }
}
*///?}
