package com.jagex.util;

import com.jagex.chunk.Chunk;
import com.jagex.map.MapRegion;
import com.jagex.map.SceneGraph;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MultiMapEncoderTest {
    @Test
    public void scenePackReopensWhenSomeChunksAreUnloaded() {
        Chunk first = chunk(0, 64, 32, 33);
        Chunk skipped = chunk(0, 128, 34, 35);
        Chunk last = chunk(64, 128, 36, 37);
        SceneGraph scene = new SceneGraph(128, 192, 4);
        MapRegion region = new MapRegion(scene, 128, 192);
        region.underlays[0][64][128] = 42;
        for (Chunk chunk : List.of(first, last)) {
            chunk.scenegraph = scene;
            chunk.mapRegion = region;
            chunk.setLoaded(true);
        }

        byte[] packed = MultiMapEncoder.encode(List.of(first, skipped, last));
        List<Chunk> decoded = MultiMapEncoder.decode(packed);

        assertEquals(2, decoded.size());
        assertEquals(1, MultiMapEncoder.getSize(packed).getX(), 0);
        assertEquals(2, MultiMapEncoder.getSize(packed).getY(), 0);
        assertRecord(first, decoded.get(0), scene.saveObjects(first), region.save_terrain_block(first));
        assertRecord(last, decoded.get(1), scene.saveObjects(last), region.save_terrain_block(last));
    }

    @Test
    public void shallowPackReopensWhenSomeChunksAreUnloaded() {
        Chunk skipped = chunk(64, 0, 32, 33);
        Chunk loaded = chunk(64, 64, 34, 35);
        loaded.objectMapData = new byte[]{1, 2, 3};
        loaded.tileMapData = new byte[]{4, 5};
        loaded.setLoaded(true);

        List<Chunk> decoded = MultiMapEncoder.decode(MultiMapEncoder.encodeShallow(List.of(skipped, loaded)));

        assertEquals(1, decoded.size());
        assertRecord(loaded, decoded.get(0), loaded.objectMapData, loaded.tileMapData);
    }

    @Test
    public void packsWithNoLoadedChunksDecodeAsEmpty() {
        List<Chunk> unloaded = List.of(chunk(0, 0, 32, 33));

        assertTrue(MultiMapEncoder.decode(MultiMapEncoder.encode(unloaded)).isEmpty());
        assertTrue(MultiMapEncoder.decode(MultiMapEncoder.encodeShallow(unloaded)).isEmpty());
    }

    private static Chunk chunk(int offsetX, int offsetY, int objectMapId, int tileMapId) {
        Chunk chunk = new Chunk((offsetX / 64 << 8) + offsetY / 64);
        chunk.offsetX = offsetX;
        chunk.offsetY = offsetY;
        chunk.objectMapId = objectMapId;
        chunk.tileMapId = tileMapId;
        return chunk;
    }

    private static void assertRecord(Chunk expected, Chunk decoded, byte[] objects, byte[] terrain) {
        assertEquals(expected.objectMapId, decoded.objectMapId);
        assertEquals(expected.tileMapId, decoded.tileMapId);
        assertEquals(expected.offsetX, decoded.offsetX);
        assertEquals(expected.offsetY, decoded.offsetY);
        assertArrayEquals(objects, decoded.objectMapData);
        assertArrayEquals(terrain, decoded.tileMapData);
    }
}
