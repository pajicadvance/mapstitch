package me.pajic.mapstitch.mixin.client;

//? <26.1 {

/*import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.pajic.mapstitch.detail.DetailTextures;
import me.pajic.mapstitch.util.ModClientUtil;
import net.minecraft.client.renderer.RenderType;
import org.objectweb.asm.Opcodes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.MapRenderer;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(MapRenderer.MapInstance.class)
public class MapRendererInstanceMixin {

    @Definition(id = "active", local = @Local(type = boolean.class))
    @Expression("active")
    @ModifyExpressionValue(
            method = "draw",
            at = @At(
                    value = "MIXINEXTRAS:EXPRESSION",
                    ordinal = 0
            )
    )
    private boolean checkCompass(boolean original) {
        return original || !ModClientUtil.hasCompass(Minecraft.getInstance(), "playerMarker");
    }

    @ModifyExpressionValue(
            method = "draw",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/gui/MapRenderer$MapInstance;renderType:Lnet/minecraft/client/renderer/RenderType;",
                    opcode = Opcodes.GETFIELD
            )
    )
    private RenderType useDetailTexture(RenderType original) {
        return DetailTextures.override != null ? RenderType.text(DetailTextures.override) : original;
    }

    @WrapOperation(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setUv(FF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            ),
            slice = @Slice(
                    to = @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;getDecorations()Ljava/lang/Iterable;"
                    )
            )
    )
    private VertexConsumer useDetailTextureUv(VertexConsumer instance, float u, float v, Operation<VertexConsumer> original) {
        return DetailTextures.override != null ? instance.setUv(u, v) : original.call(instance, u, v);
    }

    @ModifyExpressionValue(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/saveddata/maps/MapDecoration;renderOnFrame()Z"
            )
    )
    private boolean modifyRenderCondition(boolean original, @Local MapDecoration decor) {
        if (ModClientUtil.worldMapOpen || ModClientUtil.renderingMinimap) return false;
        if (ModClientUtil.DECORS_REQUIRING_COMPASS.contains(decor.type())) {
            return ModClientUtil.hasCompass(Minecraft.getInstance(), "playerMarker");
        }
        return original;
    }
}
*///?}
