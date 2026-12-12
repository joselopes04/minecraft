package jogo.voxel;

import java.util.ArrayList;
import java.util.List;

import jogo.voxel.blocks.AirBlockType;
import jogo.voxel.blocks.ChestBlockType;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.DirtBlockType;
import jogo.voxel.blocks.FurnaceBlockType;
import jogo.voxel.blocks.GrassBlockType;
import jogo.voxel.blocks.OakLogBlockType;
import jogo.voxel.blocks.OakPlankBlockType;
import jogo.voxel.blocks.StoneBlockType;
import jogo.voxel.blocks.WaterBlockType;

public class VoxelPalette {
    private final List<VoxelBlockType> types = new ArrayList<>();

    public byte register(VoxelBlockType type) {
        types.add(type);
        int id = types.size() - 1;
        if (id > 255) throw new IllegalStateException("Too many voxel block types (>255)");
        return (byte) id;
    }

    public VoxelBlockType get(byte id) {
        int idx = Byte.toUnsignedInt(id);
        if (idx < 0 || idx >= types.size()) return new AirBlockType();
        return types.get(idx);
    }

    public int size() { return types.size(); }

    public static VoxelPalette defaultPalette() {
        VoxelPalette p = new VoxelPalette();
        p.register(new AirBlockType());   // id 0
        p.register(new StoneBlockType()); // id 1
        p.register(new DirtBlockType());  // id 2
        p.register(new OakPlankBlockType());  // id 3
        p.register(new GrassBlockType());  // id 4
        p.register(new WaterBlockType()); // id 5
        p.register(new ChestBlockType());          // id 6
        p.register(new CraftingTableBlockType());  // id 7
        p.register(new FurnaceBlockType());        // id 8
        p.register(new OakLogBlockType());         // id 9
        return p;
    }

    public static final byte AIR_ID = 0;
    public static final byte STONE_ID = 1;
    public static final byte DIRT_ID = 2;
    public static final byte OAK_PLANK_ID = 3;
    public static final byte GRASS_ID = 4;
    public static final byte WATER_ID = 5;
    public static final byte CHEST_ID = 6;
    public static final byte CRAFTING_TABLE_ID = 7;
    public static final byte FURNACE_ID = 8;
    public static final byte OAK_LOG_ID = 9;
}
