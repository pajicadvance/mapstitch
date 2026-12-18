package me.pajic.mapstitch.compat;

import me.pajic.mapstitch.MapStitch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public class Maps3DCompat {

    private static final String SERVER_CLASS = "com.maps3d.map.Map3DServer";
    private static @Nullable MethodHandle capture;
    private static boolean intId;
    private static boolean resolved;

    public static void capture(Level level, MapId mapId, MapItemSavedData data) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!resolved) resolve();
        if (capture == null) return;
        try {
            if (intId) capture.invoke(serverLevel, mapId.id(), data);
            else capture.invoke(serverLevel, mapId, data);
        } catch (Throwable t) {
            capture = null;
            MapStitch.LOGGER.error("Failed to capture 3D map data, disabling 3D Maps compatibility", t);
        }
    }

    private static void resolve() {
        resolved = true;
        try {
            Class<?> server = Class.forName(SERVER_CLASS);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            try {
                capture = lookup.findStatic(server, "capture", MethodType.methodType(void.class, ServerLevel.class, MapId.class, MapItemSavedData.class));
            } catch (NoSuchMethodException e) {
                capture = lookup.findStatic(server, "capture", MethodType.methodType(void.class, ServerLevel.class, int.class, MapItemSavedData.class));
                intId = true;
            }
        } catch (ReflectiveOperationException e) {
            MapStitch.LOGGER.warn("3D Maps is installed but its capture method could not be found, disabling 3D Maps compatibility");
        }
    }
}
