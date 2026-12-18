package me.pajic.mapstitch.mixin.client;

//? <26.1 {

/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import me.pajic.mapstitch.detail.DetailTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.MapRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(MapRenderer.class)
public class MapRendererLegacyMixin {

    @WrapMethod(method = "render")
    private void useWorldDetailTexture(PoseStack poseStack, MultiBufferSource buffer, MapId id, MapItemSavedData data, boolean active, int light, Operation<Void> original) {
        if (DetailTextures.location != DetailTextures.Location.HAND) {
            original.call(poseStack, buffer, id, data, active, light);
            return;
        }
        DetailTextures.override = DetailTextures.get(Minecraft.getInstance(), id, data, active ? DetailTextures.Location.ITEM_FRAME : DetailTextures.Location.HAND);
        try {
            original.call(poseStack, buffer, id, data, active, light);
        } finally {
            DetailTextures.override = null;
        }
    }
}
*///?}
