package me.pajic.mapstitch.platform.neoforge;

//? neoforge {

/*import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.keybind.ModKeybinds;
import me.pajic.mapstitch.minimap.MinimapOverlay;
import me.pajic.mapstitch.networking.ClientNetworkEvents;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

//? >=26.1 {
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import me.pajic.mapstitch.networking.payload.S2CDimensionIds;
import me.pajic.mapstitch.networking.payload.S2COpenWorldMapScreen;
import me.pajic.mapstitch.networking.payload.S2CPlaySound;
import me.pajic.mapstitch.networking.payload.S2CSyncPins;
import me.pajic.mapstitch.networking.payload.S2CMapDetail;
import me.pajic.mapstitch.networking.payload.S2CFoliageColors;
import me.pajic.mapstitch.networking.payload.S2CSyncWorldMap;
//?} else {
/^import me.pajic.mapstitch.component.ModDataComponents;
import me.pajic.mapstitch.item.ModItems;
import me.pajic.mapstitch.pin.PinUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
^///?}

@EventBusSubscriber(modid = MapStitch.MOD_ID, value = Dist.CLIENT)
public class NeoforgeClientEventSubscriber {

	@SubscribeEvent
	public static void onClientSetup(final FMLCommonSetupEvent event) {
        MapStitch.onInitializeClient();
        //? <26.1 {
        /^ItemProperties.register(
                ModItems.ATLAS,
                MapStitch.id("atlas_fullness"),
                (stack, level, entity, i) -> stack.getOrDefault(ModDataComponents.ATLAS_FULLNESS, 0)
        );
        ^///?}
	}

    @SubscribeEvent
    private static void initKeybinds(RegisterKeyMappingsEvent event) {
        //? >=26.1 {
        event.registerCategory(new KeyMapping.Category(ModKeybinds.KEYS_ID));
        event.registerCategory(new KeyMapping.Category(ModKeybinds.KEYS_WORLD_MAP_ID));
        //?}
        event.register(ModKeybinds.OPEN_WORLD_MAP);
        event.register(ModKeybinds.TOGGLE_MINIMAP);
        event.register(ModKeybinds.SCALE_UP);
        event.register(ModKeybinds.SCALE_DOWN);
        event.register(ModKeybinds.DIMENSION_UP);
        event.register(ModKeybinds.DIMENSION_DOWN);
        event.register(ModKeybinds.FOLLOW_PLAYER);
        event.register(ModKeybinds.TOGGLE_GRID);
        event.register(ModKeybinds.EJECT_MAP);
        event.register(ModKeybinds.TOGGLE_HELP);
        event.register(ModKeybinds.TOGGLE_PIN_MODE);
    }

    @SubscribeEvent
    private static void onClientTick(ClientTickEvent.Post event) {
        ModKeybinds.onClientTick(Minecraft.getInstance());
        ClientNetworkEvents.tickMapDetails();
    }

    //? >=26.1 {
    @SubscribeEvent
    private static void initNetworking(RegisterClientPayloadHandlersEvent event) {
        event.register(S2CDimensionIds.TYPE, (payload, c) ->
                ClientNetworkEvents.setDimensionIds(payload)
        );
        event.register(S2COpenWorldMapScreen.TYPE, (payload, context) ->
                ClientNetworkEvents.openWorldMapScreen(context.player(), payload.scaleOverride())
        );
        event.register(S2CSyncWorldMap.TYPE, (p, c) ->
                ClientNetworkEvents.syncWorldMapScreen()
        );
        event.register(S2CPlaySound.TYPE, (payload, context) ->
                ClientNetworkEvents.playSound(context.player(), payload.sound())
        );
        event.register(S2CSyncPins.TYPE, (payload, c) ->
                ClientNetworkEvents.syncPins(payload)
        );
        event.register(S2CMapDetail.TYPE, (payload, c) ->
                ClientNetworkEvents.handleMapDetail(payload)
        );
        event.register(S2CFoliageColors.TYPE, (payload, c) ->
                ClientNetworkEvents.setFoliageColors(payload)
        );
    }
    //?} else {
    /^@SubscribeEvent
    public static void initItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> 0xFF000000 | (tintIndex == 0 ? PinUtil.colorOf(stack) : PinUtil.DEFAULT_COLOR),
                ModItems.ATLAS_PIN
        );
    }
    ^///?}

    @SubscribeEvent
    private static void initHudLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(
                VanillaGuiLayers.EFFECTS,
                MapStitch.id("minimap"),
                (context, dt) -> MinimapOverlay.render(context)
        );
    }
}
*///?}
