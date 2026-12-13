package jogo.voxel;

import java.util.ArrayList;
import java.util.List;

import jogo.voxel.blocks.AirBlockType;
import jogo.voxel.blocks.ChestBlockType;
import jogo.voxel.blocks.AirBlockType;
import jogo.voxel.blocks.CactusBlockType;
import jogo.voxel.blocks.ChestBlockType;
import jogo.voxel.blocks.CoalOreBlockType;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.DirtBlockType;
import jogo.voxel.blocks.FurnaceBlockType;
import jogo.voxel.blocks.GrassBlockType;
import jogo.voxel.blocks.OakLogBlockType;
import jogo.voxel.blocks.OakPlankBlockType;
import jogo.voxel.blocks.WaterBlockType;

import jogo.voxel.blocks.GravelBlockType;
import jogo.voxel.blocks.LavaBlockType;
import jogo.voxel.blocks.LogBlockType;
import jogo.voxel.blocks.PlanksBlockType;
import jogo.voxel.blocks.SandBlockType;
import jogo.voxel.blocks.StoneBlockType;
import jogo.voxel.blocks.WaterBlockType;
import jogo.voxel.blocks.WoodBlockType;

/**
 * Registo de tipos de bloco com ids fixos, agrupados por categoria:
 *
 *   0        ar
 *   1–19     terreno natural
 *   20–29    líquidos
 *   30–49    minérios
 *   50–59    troncos (logs)    -> 50 + WoodType.ordinal()
 *   60–69    tábuas (planks)   -> 60 + WoodType.ordinal()
 *   70–79    folhas (leaves)   -> 70 + WoodType.ordinal()
 *   80–89    plantas
 *   90–99    blocos interativos
 *   100–127  construção (reservado)
 */
public class VoxelPalette {
    /** Maior id permitido: acima de 127 o byte fica negativo e o item deixa de se poder colocar. */

    private static final VoxelBlockType AIR = new AirBlockType();
    private final VoxelBlockType[] types = new VoxelBlockType[MAX_ID + 1];

    public void register(int id, VoxelBlockType type) {
        if (id < 0 || id > MAX_ID)
            throw new IllegalArgumentException("Id fora do intervalo 0-" + MAX_ID + ": " + id);
        if (types[id] != null)
            throw new IllegalStateException("Id " + id + " já usado por " + types[id].getName()
                    + " (a tentar registar " + type.getName() + ")");
        types[id] = type;
    }

    public VoxelBlockType get(byte id) {
        int idx = Byte.toUnsignedInt(id);
        if (idx > MAX_ID || types[idx] == null) return AIR;
        return types[idx];
    }

    // ---------- Faixas ----------
    public static final int TERRAIN_START     = 1,   TERRAIN_END     = 19;
    public static final int LIQUID_START      = 20,  LIQUID_END      = 29;
    public static final int ORE_START         = 30,  ORE_END         = 49;
    public static final int LOG_START         = 50,  LOG_END         = 59;
    public static final int PLANKS_START      = 60,  PLANKS_END      = 69;
    public static final int LEAVES_START      = 70,  LEAVES_END      = 79;
    public static final int PLANT_START       = 80,  PLANT_END       = 89;
    public static final int INTERACTIVE_START = 90,  INTERACTIVE_END = 99;
    public static final int BUILDING_START    = 100, BUILDING_END    = 127;

    // ---------- Ar ----------
    public static final byte AIR_ID = 0;

    // ---------- Terreno (1–19) ----------
    public static final byte STONE_ID  = 1;
    public static final byte DIRT_ID   = 2;
    public static final byte GRASS_ID  = 3;
    public static final byte SAND_ID   = 4;
    public static final byte GRAVEL_ID = 5;

    // ---------- Líquidos (20–29) ----------
    public static final byte WATER_ID = 20;
    public static final byte LAVA_ID  = 21;

    // ---------- Minérios (30–49) ----------
    public static final byte COAL_ORE_ID = 30;

    // ---------- Madeiras (50–79) ----------
    public static final byte WOOD_ID = 59; // bloco "wood" antigo

    public static byte logId(WoodType w)    { return (byte) (LOG_START + w.ordinal()); }
    public static byte planksId(WoodType w) { return (byte) (PLANKS_START + w.ordinal()); }
    public static byte leavesId(WoodType w) { return (byte) (LEAVES_START + w.ordinal()); }

    // ---------- Plantas (80–89) ----------
    public static final byte CACTUS_ID = 80;

    // ---------- Interativos (90–99) ----------
    public static final byte CHEST_ID          = 90;
    public static final byte CRAFTING_TABLE_ID = 91;
    public static final byte FURNACE_ID        = 92;

    public static VoxelPalette defaultPalette() {
        VoxelPalette p = new VoxelPalette();
        p.register(AIR_ID, AIR);

        // Terreno
        p.register(STONE_ID,  new StoneBlockType());
        p.register(DIRT_ID,   new DirtBlockType());
        p.register(GRASS_ID,  new GrassBlockType());
        p.register(SAND_ID,   new SandBlockType());
        p.register(GRAVEL_ID, new GravelBlockType());

        // Líquidos
        p.register(WATER_ID, new WaterBlockType());
        p.register(LAVA_ID,  new LavaBlockType());

        // Minérios
        p.register(COAL_ORE_ID, new CoalOreBlockType());

        // Madeiras: log, planks e folhas de cada tipo
        for (WoodType w : WoodType.values()) {
            p.register(logId(w),    new LogBlockType(w));
            p.register(planksId(w), new PlanksBlockType(w));
            p.register(leavesId(w), new LeavesBlockType(w));
        }
        p.register(WOOD_ID, new WoodBlockType());

        // Plantas
        p.register(CACTUS_ID, new CactusBlockType());

        // Interativos
        p.register(CHEST_ID,          new ChestBlockType());
        p.register(CRAFTING_TABLE_ID, new CraftingTableBlockType());
        p.register(FURNACE_ID,        new FurnaceBlockType());
        return p;
    }
}
