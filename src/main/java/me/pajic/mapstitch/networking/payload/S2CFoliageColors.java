package me.pajic.mapstitch.networking.payload;

import me.pajic.mapstitch.MapStitch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public record S2CFoliageColors(Map<String, Integer> colors) implements CustomPacketPayload {

    public static final int MAX_ENTRIES = 4096;
    public static final Type<S2CFoliageColors> TYPE = new Type<>(MapStitch.id("foliage_colors"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CFoliageColors> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.colors.size());
                payload.colors.forEach((block, color) -> {
                    buf.writeUtf(block);
                    buf.writeInt(color);
                });
            },
            buf -> {
                int count = buf.readVarInt();
                if (count < 0 || count > MAX_ENTRIES) throw new IllegalArgumentException("Too many foliage colors: " + count);
                Map<String, Integer> colors = new HashMap<>(count);
                for (int i = 0; i < count; i++) colors.put(buf.readUtf(), buf.readInt());
                return new S2CFoliageColors(colors);
            }
    );

    @Override @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
