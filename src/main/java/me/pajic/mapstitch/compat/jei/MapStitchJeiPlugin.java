package me.pajic.mapstitch.compat.jei;

import dev.kikugie.fletching_table.annotation.fabric.Entrypoint;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.compat.ExampleRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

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
        registration.addRecipes(RecipeTypes.CRAFTING, ExampleRecipes.create(level, "jei"));
    }
}
