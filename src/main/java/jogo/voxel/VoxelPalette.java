package jogo.voxel;

import jogo.voxel.blocks.AirBlockType;
import jogo.voxel.blocks.BedrockBlockType;
import jogo.voxel.blocks.CactusBlockType;
import jogo.voxel.blocks.ChestBlockType;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.DirtBlockType;
import jogo.voxel.blocks.FamilyBlockType;
import jogo.voxel.blocks.FurnaceBlockType;
import jogo.voxel.blocks.GravelBlockType;
import jogo.voxel.blocks.IceBlockType;
import jogo.voxel.blocks.LavaBlockType;
import jogo.voxel.blocks.SandBlockType;
import jogo.voxel.blocks.SnowBlockType;
import jogo.voxel.blocks.WaterBlockType;
import jogo.voxel.blocks.WoodBlockType;

/**
 * Registo de tipos de bloco com ids fixos, agrupados por categoria:
 *
 *   0        ar
 *   1–9      terreno natural (solo)
 *   10–19    pedras naturais   -> 10 + StoneType.index()
 *   20–29    líquidos
 *   30–34    minérios           -> 30 + OreType.index()
 *   35–39    minérios deepslate -> 35 + OreType.index()
 *   40–49    blocos de recurso  -> 40 + OreType.index()
 *   50–59    troncos (logs)    -> 50 + WoodType.index()
 *   60–69    tábuas (planks)   -> 60 + WoodType.index()
 *   70–79    folhas (leaves)   -> 70 + WoodType.index()
 *   80–89    plantas
 *   90–99    blocos interativos
 *   100–109  pedras polidas    -> 100 + StoneType.index()
 *   110–119  tijolos de pedra  -> 110 + StoneType.index()
 *   120–127  relvas            -> 120 + GrassType.index() (exceto PLAINS, que fica no id 3)
 */
public class VoxelPalette {
    /**
     * Maior id permitido. O byte do Java vai de -128 a 127: um id de 128 ou mais fica negativo
     * e {@code Item.getBlockId() < 0} quer dizer "não se pode colocar".
     */
    public static final int MAX_ID = Byte.MAX_VALUE; // 127

    private static final VoxelBlockType AIR = new AirBlockType();
    private final VoxelBlockType[] types = new VoxelBlockType[MAX_ID + 1];

    public void register(int id, VoxelBlockType type) {
        if (id < 0 || id > MAX_ID)
            throw new IllegalArgumentException("Id fora do intervalo 0-" + MAX_ID + ": " + id);
        if (types[id] != null)
            throw new IllegalStateException("Id " + id + " já usado por " + types[id].getName()
                    + " (a tentar registar " + type.getName() + ")");
        // Um tier exigido sem ferramenta preferida tornaria o bloco impossível de partir
        if (type.getRequiredTier() != VoxelBlockType.NO_TOOL_REQUIRED && type.getPreferredTool() == null)
            throw new IllegalStateException(type.getName() + ": getRequiredTier() exige getPreferredTool() != null");
        types[id] = type;
    }

    /** Regista um bloco por cada tipo e parte de uma família (só as partes que o tipo tem). */
    private <P extends BlockPart> void registerFamily(BlockFamily<P>[] families, P[] parts) {
        for (BlockFamily<P> family : families) {
            for (P part : parts) {
                if (family.hasPart(part)) {
                    register(family.blockId(part), new FamilyBlockType<>(family, part));
                }
            }
        }
    }

    public VoxelBlockType get(byte id) {
        int idx = Byte.toUnsignedInt(id);
        if (idx > MAX_ID || types[idx] == null) return AIR;
        return types[idx];
    }

    // ---------- Faixas ----------
    public static final int TERRAIN_START     = 1,   TERRAIN_END     = 9;
    public static final int STONE_START       = 10,  STONE_END       = 19;
    public static final int LIQUID_START      = 20,  LIQUID_END      = 29;
    public static final int ORE_START         = 30,  ORE_END         = 49;
    public static final int LOG_START         = 50,  LOG_END         = 59;
    public static final int PLANKS_START      = 60,  PLANKS_END      = 69;
    public static final int LEAVES_START      = 70,  LEAVES_END      = 79;
    public static final int PLANT_START       = 80,  PLANT_END       = 89;
    public static final int INTERACTIVE_START = 90,  INTERACTIVE_END = 99;
    public static final int BUILDING_START    = 100, BUILDING_END    = 119;
    public static final int POLISHED_STONE_START = 100, POLISHED_STONE_END = 109;
    public static final int STONE_BRICKS_START   = 110, STONE_BRICKS_END   = 119;
    public static final int GRASS_START       = 120, GRASS_END       = 127;

    // ---------- Ar ----------
    public static final byte AIR_ID = 0;

    // ---------- Terreno (1–9) ----------
    public static final byte DIRT_ID   = 2;
    public static final byte GRASS_ID  = 3;
    public static final byte SAND_ID   = 4;
    public static final byte GRAVEL_ID = 5;
    public static final byte SNOW_ID   = 6;
    public static final byte ICE_ID    = 7;
    public static final byte BEDROCK_ID = 8;

    /**
     * Id = start + index, garantindo que fica dentro de [start, end].
     * Falha logo (ao carregar a classe) se um enum novo sair da sua faixa e invadir a seguinte.
     */
    static byte idInRange(int start, int end, int index, Object what) {
        int id = start + index;
        if (index < 0 || id > end)
            throw new IllegalStateException(what + " com índice " + index
                    + " fora da faixa " + start + "–" + end);
        return (byte) id;
    }

    // ---------- Relvas (3 = planícies, 120–127 restantes) ----------
    /**
     * Id do bloco de uma relva, ex. grassId(SNOW) = 126.
     * A relva das planícies é a relva original e mantém o id 3 (saves antigos continuam válidos).
     */
    public static byte grassId(GrassType g) {
        if (g == GrassType.PLAINS) return GRASS_ID; // exceção: relva original, fica no id 3
        return idInRange(GRASS_START, GRASS_END, g.index(), "Relva " + g);
    }

    // Atalhos com nome para cada relva (o valor vem sempre de grassId, não mudar à mão)
    public static final byte PLAINS_GRASS_ID  = grassId(GrassType.PLAINS);  // 3
    public static final byte SAVANNA_GRASS_ID = grassId(GrassType.SAVANNA); // 122
    public static final byte FOREST_GRASS_ID  = grassId(GrassType.FOREST);  // 123
    public static final byte JUNGLE_GRASS_ID  = grassId(GrassType.JUNGLE);  // 124
    public static final byte SWAMP_GRASS_ID   = grassId(GrassType.SWAMP);   // 125
    public static final byte SNOW_GRASS_ID    = grassId(GrassType.SNOW);    // 126

    // ---------- Pedras (10–19 naturais, 100–109 polidas, 110–119 tijolos) ----------
    public static byte stoneId(StoneType s) { return stoneId(s, StonePart.RAW); }

    /** Id do bloco de uma pedra e variante, ex. stoneId(GRANITE, POLISHED) = 101. */
    public static byte stoneId(StoneType s, StonePart p) {
        return switch (p) {
            case RAW      -> idInRange(STONE_START,          STONE_END,          s.index(), "Pedra " + s);
            case POLISHED -> idInRange(POLISHED_STONE_START, POLISHED_STONE_END, s.index(), "Pedra polida " + s);
            case BRICKS   -> idInRange(STONE_BRICKS_START,   STONE_BRICKS_END,   s.index(), "Tijolos de " + s);
        };
    }

    // Atalhos com nome para cada pedra (o valor vem sempre de stoneId, não mudar à mão)
    public static final byte STONE_ID              = stoneId(StoneType.STONE);                        // 10
    public static final byte SMOOTH_STONE_ID       = stoneId(StoneType.STONE, StonePart.POLISHED);    // 100
    public static final byte STONE_BRICKS_ID       = stoneId(StoneType.STONE, StonePart.BRICKS);      // 110

    public static final byte GRANITE_ID            = stoneId(StoneType.GRANITE);                      // 11
    public static final byte POLISHED_GRANITE_ID   = stoneId(StoneType.GRANITE, StonePart.POLISHED);  // 101

    public static final byte DIORITE_ID            = stoneId(StoneType.DIORITE);                      // 12
    public static final byte POLISHED_DIORITE_ID   = stoneId(StoneType.DIORITE, StonePart.POLISHED);  // 102

    public static final byte ANDESITE_ID           = stoneId(StoneType.ANDESITE);                     // 13
    public static final byte POLISHED_ANDESITE_ID  = stoneId(StoneType.ANDESITE, StonePart.POLISHED); // 103

    public static final byte DEEPSLATE_ID          = stoneId(StoneType.DEEPSLATE);                    // 14
    public static final byte POLISHED_DEEPSLATE_ID = stoneId(StoneType.DEEPSLATE, StonePart.POLISHED); // 104
    public static final byte DEEPSLATE_BRICKS_ID   = stoneId(StoneType.DEEPSLATE, StonePart.BRICKS);  // 114

    public static final byte TUFF_ID               = stoneId(StoneType.TUFF);                         // 15
    public static final byte TUFF_BRICKS_ID        = stoneId(StoneType.TUFF, StonePart.BRICKS);       // 115

    public static final byte CALCITE_ID            = stoneId(StoneType.CALCITE);                      // 16

    // ---------- Líquidos (20–29) ----------
    public static final byte WATER_ID = 20;
    public static final byte LAVA_ID  = 21;

    // ---------- Minérios (30–34), minérios de deepslate (35–39) e blocos de recurso (40–49) ----------
    public static final int ORE_DEEPSLATE_START = 35;
    public static final int ORE_BLOCK_START     = 40;

    /** Id do bloco de um minério e parte, ex. oreId(IRON, DEEPSLATE_ORE) = 36, oreId(IRON, BLOCK) = 41. */
    public static byte oreId(OreType o, OrePart p) {
        // Cada parte tem 5 ids: um 6.º minério (index 5) invadiria a parte seguinte (ex. 35 = deepslate_coal_ore)
        return switch (p) {
            case ORE           -> idInRange(ORE_START,           ORE_DEEPSLATE_START - 1, o.index(), "Minério " + o);
            case DEEPSLATE_ORE -> idInRange(ORE_DEEPSLATE_START, ORE_BLOCK_START - 1,     o.index(), "Minério de deepslate " + o);
            case BLOCK         -> idInRange(ORE_BLOCK_START,     ORE_END,                 o.index(), "Bloco de " + o);
        };
    }

    // Atalhos com nome para cada minério (o valor vem sempre de oreId, não mudar à mão)
    public static final byte COAL_ORE_ID              = oreId(OreType.COAL,    OrePart.ORE);           // 30
    public static final byte IRON_ORE_ID              = oreId(OreType.IRON,    OrePart.ORE);           // 31
    public static final byte GOLD_ORE_ID              = oreId(OreType.GOLD,    OrePart.ORE);           // 32
    public static final byte DIAMOND_ORE_ID           = oreId(OreType.DIAMOND, OrePart.ORE);           // 33
    public static final byte EMERALD_ORE_ID           = oreId(OreType.EMERALD, OrePart.ORE);           // 34

    public static final byte DEEPSLATE_COAL_ORE_ID    = oreId(OreType.COAL,    OrePart.DEEPSLATE_ORE); // 35
    public static final byte DEEPSLATE_IRON_ORE_ID    = oreId(OreType.IRON,    OrePart.DEEPSLATE_ORE); // 36
    public static final byte DEEPSLATE_GOLD_ORE_ID    = oreId(OreType.GOLD,    OrePart.DEEPSLATE_ORE); // 37
    public static final byte DEEPSLATE_DIAMOND_ORE_ID = oreId(OreType.DIAMOND, OrePart.DEEPSLATE_ORE); // 38
    public static final byte DEEPSLATE_EMERALD_ORE_ID = oreId(OreType.EMERALD, OrePart.DEEPSLATE_ORE); // 39

    public static final byte COAL_BLOCK_ID            = oreId(OreType.COAL,    OrePart.BLOCK);         // 40
    public static final byte IRON_BLOCK_ID            = oreId(OreType.IRON,    OrePart.BLOCK);         // 41
    public static final byte GOLD_BLOCK_ID            = oreId(OreType.GOLD,    OrePart.BLOCK);         // 42
    public static final byte DIAMOND_BLOCK_ID         = oreId(OreType.DIAMOND, OrePart.BLOCK);         // 43
    public static final byte EMERALD_BLOCK_ID         = oreId(OreType.EMERALD, OrePart.BLOCK);         // 44

    // ---------- Madeiras (50–79) ----------
    public static final byte WOOD_ID = 59; // bloco "wood" antigo

    // Troncos só até 58: o 59 é o bloco "wood" antigo (WOOD_ID)
    public static byte logId(WoodType w)    { return idInRange(LOG_START,    WOOD_ID - 1, w.index(), "Tronco " + w); }
    public static byte planksId(WoodType w) { return idInRange(PLANKS_START, PLANKS_END,  w.index(), "Tábuas " + w); }
    public static byte leavesId(WoodType w) { return idInRange(LEAVES_START, LEAVES_END,  w.index(), "Folhas " + w); }

    /** Id do bloco de uma madeira e parte, ex. woodId(BIRCH, PLANKS) = 61. */
    public static byte woodId(WoodType w, WoodPart p) {
        return switch (p) {
            case LOG    -> logId(w);
            case PLANKS -> planksId(w);
            case LEAVES -> leavesId(w);
        };
    }

    // Atalhos com nome para cada madeira (log 50+, planks 60+, leaves 70+)
    public static final byte OAK_LOG_ID         = logId(WoodType.OAK);         // 50
    public static final byte OAK_PLANKS_ID      = planksId(WoodType.OAK);      // 60
    public static final byte OAK_LEAVES_ID      = leavesId(WoodType.OAK);      // 70

    public static final byte BIRCH_LOG_ID       = logId(WoodType.BIRCH);       // 51
    public static final byte BIRCH_PLANKS_ID    = planksId(WoodType.BIRCH);    // 61
    public static final byte BIRCH_LEAVES_ID    = leavesId(WoodType.BIRCH);    // 71

    public static final byte SPRUCE_LOG_ID      = logId(WoodType.SPRUCE);      // 52
    public static final byte SPRUCE_PLANKS_ID   = planksId(WoodType.SPRUCE);   // 62
    public static final byte SPRUCE_LEAVES_ID   = leavesId(WoodType.SPRUCE);   // 72

    public static final byte JUNGLE_LOG_ID      = logId(WoodType.JUNGLE);      // 53
    public static final byte JUNGLE_PLANKS_ID   = planksId(WoodType.JUNGLE);   // 63
    public static final byte JUNGLE_LEAVES_ID   = leavesId(WoodType.JUNGLE);   // 73

    public static final byte ACACIA_LOG_ID      = logId(WoodType.ACACIA);      // 54
    public static final byte ACACIA_PLANKS_ID   = planksId(WoodType.ACACIA);   // 64
    public static final byte ACACIA_LEAVES_ID   = leavesId(WoodType.ACACIA);   // 74

    public static final byte DARK_OAK_LOG_ID    = logId(WoodType.DARK_OAK);    // 55
    public static final byte DARK_OAK_PLANKS_ID = planksId(WoodType.DARK_OAK); // 65
    public static final byte DARK_OAK_LEAVES_ID = leavesId(WoodType.DARK_OAK); // 75

    // ---------- Plantas (80–89) ----------
    public static final byte CACTUS_ID = 80;

    // ---------- Interativos (90–99) ----------
    public static final byte CHEST_ID          = 90;
    public static final byte CRAFTING_TABLE_ID = 91;
    public static final byte FURNACE_ID        = 92;
    public static final byte FURNACE_LIT_ID    = 93; // a mesma fornalha, enquanto está acesa

    public static VoxelPalette defaultPalette() {
        VoxelPalette p = new VoxelPalette();
        p.register(AIR_ID, AIR);

        // Terreno
        p.register(DIRT_ID,   new DirtBlockType());
        p.register(SAND_ID,   new SandBlockType());
        p.register(GRAVEL_ID, new GravelBlockType());
        p.register(SNOW_ID,   new SnowBlockType());
        p.register(ICE_ID,    new IceBlockType());
        p.register(BEDROCK_ID, new BedrockBlockType());

        // Relvas: uma por bioma (a das planícies fica no id 3)
        p.registerFamily(GrassType.values(), GrassPart.values());

        // Pedras: um bloco por cada variante que a pedra tem (natural, polida, tijolos)
        p.registerFamily(StoneType.values(), StonePart.values());

        // Líquidos
        p.register(WATER_ID, new WaterBlockType());
        p.register(LAVA_ID,  new LavaBlockType());

        // Minérios: minério e bloco de recurso de cada tipo
        p.registerFamily(OreType.values(), OrePart.values());

        // Madeiras: log, planks e folhas de cada tipo
        p.registerFamily(WoodType.values(), WoodPart.values());
        p.register(WOOD_ID, new WoodBlockType());

        // Plantas
        p.register(CACTUS_ID, new CactusBlockType());

        // Interativos
        p.register(CHEST_ID,          new ChestBlockType());
        p.register(CRAFTING_TABLE_ID, new CraftingTableBlockType());
        p.register(FURNACE_ID,        new FurnaceBlockType(false));
        p.register(FURNACE_LIT_ID,    new FurnaceBlockType(true));
        return p;
    }
}