package me.pajic.mapstitch.networking.payload;

import me.pajic.mapstitch.MapStitch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

public record S2CMapDetail(int mapId, Kind kind, byte[] data) implements CustomPacketPayload {

    public static final int MAX_DATA = 1 << 19;
    public static final Type<S2CMapDetail> TYPE = new Type<>(MapStitch.id("map_detail"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CMapDetail> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.mapId);
                buf.writeByte(payload.kind.ordinal());
                buf.writeByteArray(payload.data);
            },
            buf -> {
                int mapId = buf.readVarInt();
                int kind = buf.readUnsignedByte();
                if (kind >= Kind.VALUES.length) throw new IllegalArgumentException("Unknown map detail kind: " + kind);
                return new S2CMapDetail(mapId, Kind.VALUES[kind], buf.readByteArray(MAX_DATA));
            }
    );

    public static S2CMapDetail status(int mapId, Kind kind) {
        return new S2CMapDetail(mapId, kind, new byte[0]);
    }

    @Override @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Kind {
        FULL, PATCH, UP_TO_DATE, UNAVAILABLE;

        static final Kind[] VALUES = values();
    }
}
