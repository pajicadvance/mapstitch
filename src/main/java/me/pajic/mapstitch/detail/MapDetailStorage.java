package me.pajic.mapstitch.detail;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import me.pajic.mapstitch.MapStitch;
import me.pajic.mapstitch.extension.MapItemSavedDataExtension;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.ByteBuffer;

public class MapDetailStorage {

    public static final String KEY = "mapstitch:detail";

    public static Codec<MapItemSavedData> wrap(Codec<MapItemSavedData> original) {
        return new Codec<>() {
            @Override @NotNull
            public <T> DataResult<Pair<MapItemSavedData, T>> decode(@NotNull DynamicOps<T> ops, @NotNull T input) {
                return original.decode(ops, input).map(pair -> {
                    ops.get(input, KEY)
                            .flatMap(element -> Codec.BYTE_BUFFER.parse(ops, element))
                            .result()
                            .ifPresent(buffer -> load(pair.getFirst(), toArray(buffer)));
                    return pair;
                });
            }

            @Override @NotNull
            public <T> DataResult<T> encode(@NotNull MapItemSavedData input, @NotNull DynamicOps<T> ops, @NotNull T prefix) {
                DataResult<T> result = original.encode(input, ops, prefix);
                byte[] data = save(input);
                if (data == null) return result;
                return result.flatMap(encoded -> Codec.BYTE_BUFFER.encodeStart(ops, ByteBuffer.wrap(data))
                        .flatMap(value -> ops.mergeToMap(encoded, ops.createString(KEY), value)));
            }
        };
    }

    public static void load(MapItemSavedData data, byte[] bytes) {
        try {
            ((MapItemSavedDataExtension) data).mapstitch$setDetail(MapDetail.decode(bytes));
        } catch (IOException e) {
            MapStitch.LOGGER.warn("Couldn't read map detail data, it will be recorded again", e);
        }
    }

    @Nullable
    public static byte[] save(MapItemSavedData data) {
        MapDetail detail = ((MapItemSavedDataExtension) data).mapstitch$getDetail();
        return detail == null ? null : detail.encodeForSave();
    }

    private static byte[] toArray(ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.duplicate().get(bytes);
        return bytes;
    }
}
