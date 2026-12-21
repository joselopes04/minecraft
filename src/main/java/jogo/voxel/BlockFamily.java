package jogo.voxel;

import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.Item;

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
}
