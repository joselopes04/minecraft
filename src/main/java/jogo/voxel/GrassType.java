package jogo.voxel;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import jogo.gameobject.item.ToolType;

/**
 * Tipos de relva, um por bioma. Cada relva tem um índice FIXO que define o id do bloco:
 *   120 + index -> relva (ex. 122 = savanna_grass)
 * Exceção: PLAINS é a relva original ("grass", id 3), para não estragar saves nem texturas antigas.
 * Para acrescentar uma relva: uma linha aqui (com o próximo índice livre, máx. 7) + as texturas
 * {@code Textures/Blocos/<nome>_top.png}, {@code _side.png}, {@code _bottom.png} e {@code Textures/Items/<nome>.png}.
 */
public enum GrassType implements BlockFamily<GrassPart> {
    /** Relva da savana. */
    SAVANNA(2),
    /** Relva original ("grass"), das planícies. */
    PLAINS(0),
    /** Relva da floresta. */
    FOREST(3),
    /** Relva da selva. */
    JUNGLE(4),
    /** Relva do pântano. */
    SWAMP(5),
    /** Relva com neve. */
    SNOW(6);

    private final int index;

    GrassType(int index) { this.index = index; }

    /**
     * Índice fixo (não depende da ordem das constantes no enum).
     *
     * @return o índice, que define o id do bloco
     */
    public int index() { return index; }

    /** Ex. SWAMP -> "swamp". */
    @Override
    public String id() { return name().toLowerCase(); }

    /** PLAINS -&gt; "grass" (relva original), os outros -&gt; {@code "<tipo>_grass"}, ex. "snow_grass". */
    @Override
    public String blockName(GrassPart part) {
        return this == PLAINS ? part.suffix() : id() + "_" + part.suffix();
    }

    @Override
    public byte blockId(GrassPart part) { return VoxelPalette.grassId(this); }

    @Override
    public boolean hasPart(GrassPart part) { return true; }

    /** A relva tem _top, _side e _bottom. */
    @Override
    public boolean isMultiTexture(GrassPart part) { return true; }

    @Override
    public boolean isOpaque(GrassPart part) { return true; }

    /** Ao partir qualquer relva, o jogador recebe terra. */
    @Override
    public Item createDrop(GrassPart part) { return new SimpleItem(SimpleItemType.DIRT); }

    @Override
    public int getHardness(GrassPart part) { return BlockConfig.Mining.CLICKS_SOFT; }

    @Override
    public ToolType getPreferredTool(GrassPart part) { return ToolType.SHOVEL; }
}
