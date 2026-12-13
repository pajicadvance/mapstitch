package me.pajic.mapstitch.networking;

import me.pajic.mapstitch.MapStitchClient;
import me.pajic.mapstitch.compat.SereneSeasonsCompat;
import me.pajic.mapstitch.detail.BlockAppearance;
import me.pajic.mapstitch.detail.ClientMapDetails;
import me.pajic.mapstitch.networking.payload.S2CFoliageColors;
import me.pajic.mapstitch.networking.payload.S2CMapDetail;
import me.pajic.mapstitch.networking.payload.S2CDimensionIds;
import me.pajic.mapstitch.networking.payload.S2CSyncPins;
import me.pajic.mapstitch.pin.ClientPins;
import me.pajic.mapstitch.util.CompatFlags;
import me.pajic.mapstitch.worldmap.WorldMapScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

public class ClientNetworkEvents {

    public static void setDimensionIds(S2CDimensionIds payload) {
        WorldMapScreen.dimensionIds = payload.dimensionIds();
    }

    public static void openWorldMapScreen(Player player, int scaleOverride) {
        player.playSound(SoundEvents.BOOK_PAGE_TURN);
        //~ if <26.1 'setScreenAndShow' -> 'setScreen'
        Minecraft.getInstance().setScreenAndShow(new WorldMapScreen(Math.max(scaleOverride, -1)));
    }

    public static void syncWorldMapScreen() {
        WorldMapScreen.clearMaps();
    }

    @SuppressWarnings("deprecation")
    public static void playSound(Player player, Holder<SoundEvent> sound) {
        if (sound.is(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT))) {
            if (MapStitchClient.CONFIG.sounds.atlasMapCreation.get()) player.playSound(sound.value());
        }
        else player.playSound(sound.value());
    }

    public static void syncPins(S2CSyncPins payload) {
        ClientPins.set(payload.pins());
    }

    public static void handleMapDetail(S2CMapDetail payload) {
        ClientMapDetails.handle(payload);
    }

    public static void setFoliageColors(S2CFoliageColors payload) {
        BlockAppearance.setDyeColors(payload.colors());
    }

    public static void tickMapDetails() {
        ClientMapDetails.tick();
        if (CompatFlags.SERENE_SEASONS_LOADED) SereneSeasonsCompat.tick(Minecraft.getInstance());
    }
}
