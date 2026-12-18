package me.pajic.mapstitch.platform.version;

//? >26.3 {

import me.pajic.mapstitch.detail.DetailTextures;
import me.pajic.mapstitch.platform.MultiVersionUtil;
import me.pajic.mapstitch.worldmap.WorldMapScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

public class Util26_4 implements MultiVersionUtil {

    @Override
    public void pushPose(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
    }

    @Override
    public void popPose(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();
    }

    @Override
    public void translatePose(GuiGraphicsExtractor graphics, float x, float y, float z) {
        graphics.pose().translate(x, y);
    }

    @Override
    public void scalePose(GuiGraphicsExtractor graphics, float f, float g, float h) {
        graphics.pose().scale(f, g);
    }

    @Override
    public void rotateDecor(GuiGraphicsExtractor graphics, byte rot) {
        graphics.pose().rotate((float) (Math.PI / 180.0) * rot * 360F / 16F);
    }

    @Override
    public void rotateDegrees(GuiGraphicsExtractor graphics, float degrees) {
        graphics.pose().rotate(Mth.DEG_TO_RAD * degrees);
    }

    @Override
    public int color(int a, int r, int g, int b) {
        return ARGB.color(a, r, g, b);
    }

    @Override
    public int playerMarkerColor(Player player) {
        return ARGB.setBrightness(ARGB.color(255, player.getUUID().hashCode()), 0.9F);
    }

    @Override
    public int as8BitChannel(float f) {
        return ARGB.as8BitChannel(f);
    }

    @Override
    public int dyeColor(DyeColor dye) {
        return CommonColors.TEXTURE_TINT_COLORS.pick(dye);
    }

    @Override
    public void renderMap(Minecraft mc, GuiGraphicsExtractor graphics, MapId id, MapItemSavedData data, @Nullable WorldMapScreen.GridPos gridPos, boolean minimap) {
        MapRenderState state = new MapRenderState();
        DetailTextures.location = minimap ? DetailTextures.Location.MINIMAP : DetailTextures.Location.WORLD_MAP;
        try {
            mc.getMapRenderer().extractRenderState(id, data, state);
        } finally {
            DetailTextures.location = DetailTextures.Location.HAND;
        }
        if (minimap) state.decorations.clear();
        else if (gridPos != null) state.decorations.forEach(decor -> WorldMapScreen.prepareDecoration(decor, gridPos));
        graphics.map(state);
    }

    @Override
    public void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int w, int h, int tw, int th) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, w, h, tw, th);
    }

    @Override
    public void blitTinted(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int w, int h, int tw, int th, int argb) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, w, h, tw, th, argb);
    }

    @Override
    public void blitSprite(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h) {
        graphics.blitSprite(GuiPipeline.TEXTURED, texture, x, y, w, h);
    }

    @Override
    public void blitDecorSprite(Minecraft mc, GuiGraphicsExtractor graphics, TextureAtlasSprite spr) {
        if (spr != null) {
            TextureHandle tex = mc.getTextureManager().getTexture(spr.atlasLocation());
            graphics.blit(
                    tex.textureView(), tex.sampler(),
                    -1, -1,
                    1, 1,
                    spr.getU0(), spr.getU1(),
                    spr.getV1(), spr.getV0()
            );
        }
    }
}
//?}
