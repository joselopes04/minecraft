package jogo.voxel;

/** Uma família de blocos. P só pode ser uma parte (P extends BlockPart). */
public interface BlockFamily<P extends BlockPart> {
    String id();
    String blockName(P part);
    byte blockId(P part);
    default boolean hasPart(P part)        { return true; }
    default boolean isMultiTexture(P part) { return false; }
    default boolean isOpaque(P part)       { return true; }
}
