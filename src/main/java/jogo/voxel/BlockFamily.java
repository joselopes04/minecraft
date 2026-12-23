package jogo.voxel;

import jogo.config.BlockConfig;
import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;

/**
 * Uma família de blocos. P só pode ser uma parte (P extends BlockPart).
 *
 * @param <P> tipo das partes da família (ex.: WoodPart, StonePart)
 */
public interface BlockFamily<P extends BlockPart> {
    /**
     * Nome base da família, usado nos nomes dos blocos e das texturas.
     *
     * @return o nome base (ex.: "oak", "granite")
     */
    String id();

    /**
     * Nome do bloco desta parte.
     *
     * @param part parte do bloco
     * @return o nome do bloco (ex.: "oak_planks")
     */
    String blockName(P part);

    /**
     * Id do bloco desta parte na VoxelPalette.
     *
     * @param part parte do bloco
     * @return o id do bloco
     */
    byte blockId(P part);

    /**
     * Diz se esta família tem a parte pedida.
     *
     * @param part parte do bloco
     * @return true se o bloco existe
     */
    boolean hasPart(P part);

    /**
     * Diz se o bloco desta parte tem uma textura por face (_top, _side, _bottom).
     *
     * @param part parte do bloco
     * @return true se usa várias texturas
     */
    boolean isMultiTexture(P part);

    /**
     * Diz se o bloco desta parte é opaco (esconde as faces dos vizinhos).
     *
     * @param part parte do bloco
     * @return true se for opaco
     */
    boolean isOpaque(P part);

    /**
     * Item que o bloco desta parte dá ao ser partido. Por omissão, o próprio bloco.
     *
     * @param part parte do bloco
     * @return o item largado
     */
    default Item createDrop(P part) { return new FamilyItem<>(this, part); }

    /**
     * Cliques base desta parte (ver VoxelBlockType#getHardness).
     *
     * @param part parte do bloco
     * @return número de cliques à mão
     */
    default int getHardness(P part) { return BlockConfig.Mining.CLICKS_OTHER; }

    /**
     * Ferramenta que acelera esta parte.
     *
     * @param part parte do bloco
     * @return a ferramenta, ou null se nenhuma ajudar
     */
    default ToolType getPreferredTool(P part) { return null; }

    /**
     * Nível mínimo de ferramenta para o bloco desta parte largar alguma coisa.
     *
     * @param part parte do bloco
     * @return o nível (VoxelBlockType.NO_TOOL_REQUIRED = parte à mão)
     */
    default int getRequiredTier(P part) { return VoxelBlockType.NO_TOOL_REQUIRED; }
}
