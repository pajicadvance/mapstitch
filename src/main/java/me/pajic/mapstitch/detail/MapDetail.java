package me.pajic.mapstitch.detail;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public class MapDetail {

    public static final int SIZE = 128;
    public static final int PIXELS = SIZE * SIZE;
    public static final int BIOME_SIZE = 32;
    public static final int BIOME_CELLS = BIOME_SIZE * BIOME_SIZE;
    public static final int UNKNOWN = 0;
    private static final int FORMAT = 1;
    private static final int MAX_PALETTE = 255;
    private static final int MAX_INFLATED = 1 << 20;
    private static final Random RANDOM = new Random();

    private long nonce;
    private int revision;
    private final List<String> blockPalette = new ArrayList<>();
    private final Object2IntMap<String> blockLookup = new Object2IntOpenHashMap<>();
    private final List<String> biomePalette = new ArrayList<>();
    private final Object2IntMap<String> biomeLookup = new Object2IntOpenHashMap<>();
    private final byte[] blocks = new byte[PIXELS];
    private final short[] heights = new short[PIXELS];
    private final byte[] waterDepths = new byte[PIXELS];
    private final byte[] lights = new byte[PIXELS];
    private final byte[] biomes = new byte[BIOME_CELLS];
    private int dirtyMinX = SIZE, dirtyMinY = SIZE, dirtyMaxX = -1, dirtyMaxY = -1;
    private boolean biomesDirty;
    private int changeCounter;
    private int biomeCounter;

    private MapDetail(long nonce, int revision) {
        this.nonce = nonce;
        this.revision = revision;
    }

    public static MapDetail create() {
        long nonce;
        do nonce = RANDOM.nextLong(); while (nonce == 0);
        return new MapDetail(nonce, 1);
    }

    public static MapDetail empty() {
        return new MapDetail(0, 0);
    }

    public long nonce() {
        return nonce;
    }

    public int revision() {
        return revision;
    }

    public int changeCounter() {
        return changeCounter;
    }

    public int biomeCounter() {
        return biomeCounter;
    }

    public String biomeCell(int cx, int cy) {
        int index = biomes[cx + cy * BIOME_SIZE] & 0xFF;
        return index == UNKNOWN || index > biomePalette.size() ? null : biomePalette.get(index - 1);
    }

    public boolean isKnown(int x, int y) {
        return blocks[x + y * SIZE] != UNKNOWN;
    }

    public String block(int x, int y) {
        int index = blocks[x + y * SIZE] & 0xFF;
        return index == UNKNOWN || index > blockPalette.size() ? null : blockPalette.get(index - 1);
    }

    public int blockIndex(int x, int y) {
        return blocks[x + y * SIZE] & 0xFF;
    }

    public List<String> blockPalette() {
        return blockPalette;
    }

    public int height(int x, int y) {
        return heights[x + y * SIZE];
    }

    public int waterDepth(int x, int y) {
        return waterDepths[x + y * SIZE] & 0xFF;
    }

    public int light(int x, int y) {
        return lights[x + y * SIZE];
    }

    public String biome(int x, int y) {
        int index = biomes[(x >> 2) + (y >> 2) * BIOME_SIZE] & 0xFF;
        return index == UNKNOWN || index > biomePalette.size() ? null : biomePalette.get(index - 1);
    }

    public boolean hasPendingChanges() {
        return dirtyMaxX >= 0 || biomesDirty;
    }

    public boolean setPixel(int x, int y, String block, int height, int waterDepth, int light) {
        int i = x + y * SIZE;
        byte b = (byte) paletteIndex(blockPalette, blockLookup, block);
        short h = (short) height;
        byte w = (byte) Math.min(waterDepth, 255);
        byte l = (byte) light;
        if (blocks[i] == b && heights[i] == h && waterDepths[i] == w && lights[i] == l) return false;
        beginChange();
        blocks[i] = b;
        heights[i] = h;
        waterDepths[i] = w;
        lights[i] = l;
        dirtyMinX = Math.min(dirtyMinX, x);
        dirtyMinY = Math.min(dirtyMinY, y);
        dirtyMaxX = Math.max(dirtyMaxX, x);
        dirtyMaxY = Math.max(dirtyMaxY, y);
        return true;
    }

    public boolean setBiome(int x, int y, String biome) {
        int i = (x >> 2) + (y >> 2) * BIOME_SIZE;
        byte b = (byte) paletteIndex(biomePalette, biomeLookup, biome);
        if (biomes[i] == b) return false;
        beginChange();
        biomes[i] = b;
        biomesDirty = true;
        biomeCounter++;
        return true;
    }

    private void beginChange() {
        changeCounter++;
    }

    private static int paletteIndex(List<String> palette, Object2IntMap<String> lookup, String value) {
        int index = lookup.getOrDefault(value, -1);
        if (index != -1) return index;
        if (palette.size() >= MAX_PALETTE) return UNKNOWN;
        palette.add(value);
        index = palette.size();
        lookup.put(value, index);
        return index;
    }

    public byte[] encodeFull() {
        return encode(revision, 0, 0, SIZE, SIZE);
    }

    public byte[] encodeForSave() {
        return encode(hasPendingChanges() ? revision + 1 : revision, 0, 0, SIZE, SIZE);
    }

    public byte[] flush() {
        if (!hasPendingChanges()) return null;
        revision++;
        byte[] data = dirtyMaxX >= 0
                ? encode(revision, dirtyMinX, dirtyMinY, dirtyMaxX - dirtyMinX + 1, dirtyMaxY - dirtyMinY + 1)
                : encode(revision, 0, 0, 0, 0);
        clearPending();
        return data;
    }

    public void clearPending() {
        dirtyMinX = SIZE;
        dirtyMinY = SIZE;
        dirtyMaxX = -1;
        dirtyMaxY = -1;
        biomesDirty = false;
    }

    private byte[] encode(int writtenRevision, int x0, int y0, int w, int h) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(FORMAT);
            out.writeLong(nonce);
            out.writeInt(writtenRevision);
            out.writeByte(x0);
            out.writeByte(y0);
            out.writeShort(w);
            out.writeShort(h);
            writePalette(out, blockPalette);
            writePalette(out, biomePalette);
            out.write(biomes);
            int previous = 0;
            for (int y = y0; y < y0 + h; y++) {
                for (int x = x0; x < x0 + w; x++) {
                    int i = x + y * SIZE;
                    out.writeByte(blocks[i]);
                }
            }
            for (int y = y0; y < y0 + h; y++) {
                for (int x = x0; x < x0 + w; x++) {
                    int i = x + y * SIZE;
                    int predicted = y > y0 ? heights[i - SIZE] : previous;
                    int delta = heights[i] - predicted;
                    if (delta > -128 && delta < 128) out.writeByte(delta);
                    else {
                        out.writeByte(-128);
                        out.writeShort(heights[i]);
                    }
                    previous = heights[i];
                }
            }
            for (int y = y0; y < y0 + h; y++) {
                for (int x = x0; x < x0 + w; x++) {
                    out.writeByte(waterDepths[x + y * SIZE]);
                }
            }
            int lit = 0;
            for (int y = y0; y < y0 + h; y++) {
                for (int x = x0; x < x0 + w; x++) {
                    if (lights[x + y * SIZE] != 0) lit++;
                }
            }
            out.writeShort(lit);
            for (int y = y0; y < y0 + h; y++) {
                for (int x = x0; x < x0 + w; x++) {
                    int i = x + y * SIZE;
                    if (lights[i] != 0) {
                        out.writeShort(i);
                        out.writeByte(lights[i]);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return deflate(bytes.toByteArray());
    }

    private static void writePalette(DataOutputStream out, List<String> palette) throws IOException {
        out.writeByte(palette.size());
        for (String s : palette) out.writeUTF(s);
    }

    public static Header readHeader(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(inflate(data)))) {
            if (in.readUnsignedByte() != FORMAT) throw new IOException("Unknown map detail format");
            long nonce = in.readLong();
            int revision = in.readInt();
            in.skipBytes(2);
            int w = in.readUnsignedShort();
            int h = in.readUnsignedShort();
            return new Header(nonce, revision, w == SIZE && h == SIZE);
        }
    }

    public static MapDetail decode(byte[] data) throws IOException {
        MapDetail detail = empty();
        detail.apply(data);
        return detail;
    }

    public void apply(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(inflate(data)))) {
            if (in.readUnsignedByte() != FORMAT) throw new IOException("Unknown map detail format");
            long newNonce = in.readLong();
            int newRevision = in.readInt();
            int x0 = in.readUnsignedByte();
            int y0 = in.readUnsignedByte();
            int w = in.readUnsignedShort();
            int h = in.readUnsignedShort();
            if (x0 + w > SIZE || y0 + h > SIZE) throw new IOException("Map detail area out of bounds");
            List<String> newBlocks = readPalette(in);
            List<String> newBiomes = readPalette(in);
            byte[] newBiomeCells = new byte[BIOME_CELLS];
            in.readFully(newBiomeCells);
            byte[] rectBlocks = new byte[w * h];
            in.readFully(rectBlocks);
            short[] rectHeights = new short[w * h];
            int previous = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int predicted = y > 0 ? rectHeights[x + (y - 1) * w] : previous;
                    int delta = in.readByte();
                    int value = delta == -128 ? in.readShort() : predicted + delta;
                    rectHeights[x + y * w] = (short) value;
                    previous = value;
                }
            }
            byte[] rectWater = new byte[w * h];
            in.readFully(rectWater);
            int lit = in.readUnsignedShort();
            byte[] newLights = new byte[w * h];
            for (int n = 0; n < lit; n++) {
                int i = in.readUnsignedShort();
                byte level = in.readByte();
                int x = (i & (SIZE - 1)) - x0, y = (i >> 7) - y0;
                if (x < 0 || y < 0 || x >= w || y >= h) throw new IOException("Map detail light out of bounds");
                newLights[x + y * w] = level;
            }

            if (!Arrays.equals(biomes, newBiomeCells) || !biomePalette.equals(newBiomes)) biomeCounter++;
            nonce = newNonce;
            revision = newRevision;
            replacePalette(blockPalette, blockLookup, newBlocks);
            replacePalette(biomePalette, biomeLookup, newBiomes);
            System.arraycopy(newBiomeCells, 0, biomes, 0, BIOME_CELLS);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = (x0 + x) + (y0 + y) * SIZE;
                    int r = x + y * w;
                    blocks[i] = rectBlocks[r];
                    heights[i] = rectHeights[r];
                    waterDepths[i] = rectWater[r];
                    lights[i] = newLights[r];
                }
            }
            changeCounter++;
        }
    }

    private static List<String> readPalette(DataInputStream in) throws IOException {
        int count = in.readUnsignedByte();
        List<String> palette = new ArrayList<>(count);
        for (int i = 0; i < count; i++) palette.add(in.readUTF());
        return palette;
    }

    private static void replacePalette(List<String> palette, Object2IntMap<String> lookup, List<String> values) {
        palette.clear();
        lookup.clear();
        for (String value : values) {
            palette.add(value);
            lookup.put(value, palette.size());
        }
    }

    private static byte[] deflate(byte[] input) {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION);
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length / 4);
        byte[] buffer = new byte[8192];
        while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer));
        deflater.end();
        return out.toByteArray();
    }

    private static byte[] inflate(byte[] input) throws IOException {
        Inflater inflater = new Inflater();
        inflater.setInput(input);
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length * 4);
        byte[] buffer = new byte[8192];
        try {
            while (!inflater.finished()) {
                int n = inflater.inflate(buffer);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) throw new IOException("Truncated map detail");
                out.write(buffer, 0, n);
                if (out.size() > MAX_INFLATED) throw new IOException("Map detail too large");
            }
        } catch (DataFormatException e) {
            throw new IOException(e);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    public record Header(long nonce, int revision, boolean full) {}
}
