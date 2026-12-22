package jogo.voxel;

import jogo.config.BlockConfig;
import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolType;

/** Uma família de blocos. P só pode ser uma parte (P extends BlockPart). */
public interface BlockFamily<P extends BlockPart> {
    String id();
    String blockName(P part);
    byte blockId(P part);
    boolean hasPart(P part);
    boolean isMultiTexture(P part);
    boolean isOpaque(P part);

    /** Item que o bloco desta parte dá ao ser partido. Por omissão, o próprio bloco. */
    default Item createDrop(P part) { return new FamilyItem<>(this, part); }

    /** Cliques base desta parte (ver VoxelBlockType#getHardness). */
    default int getHardness(P part) { return BlockConfig.Mining.CLICKS_OTHER; }

    /** Ferramenta que acelera esta parte (null = nenhuma). */
    default ToolType getPreferredTool(P part) { return null; }

    /** Nível mínimo de ferramenta (VoxelBlockType.NO_TOOL_REQUIRED = parte à mão). */
    default int getRequiredTier(P part) { return VoxelBlockType.NO_TOOL_REQUIRED; }
}
