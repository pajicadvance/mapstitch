package me.pajic.mapstitch.networking.payload;

import me.pajic.mapstitch.MapStitch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record C2SRequestMapDetails(List<Entry> entries) implements CustomPacketPayload {

    public static final int MAX_ENTRIES = 256;
    public static final Type<C2SRequestMapDetails> TYPE = new Type<>(MapStitch.id("request_map_details"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SRequestMapDetails> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.entries.size());
                for (Entry entry : payload.entries) {
                    buf.writeVarInt(entry.mapId);
                    buf.writeLong(entry.nonce);
                    buf.writeVarInt(entry.revision);
                }
            },
            buf -> {
                int count = buf.readVarInt();
                if (count < 0 || count > MAX_ENTRIES) throw new IllegalArgumentException("Too many map detail requests: " + count);
                List<Entry> entries = new ArrayList<>(count);
                for (int i = 0; i < count; i++) entries.add(new Entry(buf.readVarInt(), buf.readLong(), buf.readVarInt()));
                return new C2SRequestMapDetails(entries);
            }
    );

    @Override @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Entry(int mapId, long nonce, int revision) {}
}
