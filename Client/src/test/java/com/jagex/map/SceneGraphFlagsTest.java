package com.jagex.map;

import com.jagex.Client;
import com.jagex.chunk.Chunk;
import com.jagex.util.BitFlag;
import com.rspsi.misc.ToolType;
import com.rspsi.options.Options;
import org.junit.Test;
import org.major.map.RenderFlags;

import static org.junit.Assert.assertEquals;

public class SceneGraphFlagsTest {
    @Test
    public void applyingFlagsToSelectedTilesCanBeUndoneAndRedone() {
        Client client = new Client();
        SceneGraph scene = new SceneGraph(8, 8, 4);
        MapRegion region = new MapRegion(scene, 8, 8);
        Chunk chunk = new Chunk(0);
        chunk.mapRegion = region;
        scene.setChunk(chunk);
        scene.fill(0);
        client.sceneGraph = scene;
        client.mapRegion = region;

        ToolType previousTool = Options.currentTool.get();
        int previousPlane = Options.currentHeight.get();
        BitFlag previousFlags = Options.tileFlags.get();
        SceneGraph.clearStates();
        try {
            Options.currentTool.set(ToolType.SELECT_TILE);
            Options.currentHeight.set(0);
            BitFlag flags = new BitFlag();
            flags.flag(RenderFlags.BLOCKED_TILE);
            Options.tileFlags.set(flags);

            scene.getTile(0, 2, 2).tileSelected = true;
            scene.getTile(0, 3, 3).tileSelected = true;
            byte bridge = (byte) RenderFlags.BRIDGE_TILE.getBit();
            region.tileFlags[0][3][3] = bridge;
            region.tileFlags[0][4][4] = bridge;

            scene.setSelectedFlags();
            assertEquals(flags.encode(), region.tileFlags[0][2][2]);
            assertEquals(flags.encode(), region.tileFlags[0][3][3]);
            assertEquals(bridge, region.tileFlags[0][4][4]);
            assertEquals(ToolType.SELECT_TILE, Options.currentTool.get());

            SceneGraph.undo();
            assertEquals(0, region.tileFlags[0][2][2]);
            assertEquals(bridge, region.tileFlags[0][3][3]);
            assertEquals(bridge, region.tileFlags[0][4][4]);

            SceneGraph.redo();
            assertEquals(flags.encode(), region.tileFlags[0][2][2]);
            assertEquals(flags.encode(), region.tileFlags[0][3][3]);
            assertEquals(bridge, region.tileFlags[0][4][4]);
        } finally {
            SceneGraph.clearStates();
            SceneGraph.onCycleEnd.clear();
            Options.currentTool.set(previousTool);
            Options.currentHeight.set(previousPlane);
            Options.tileFlags.set(previousFlags);
        }
    }
}
