package jogo.voxel;

/** Uma família de blocos. P só pode ser uma parte (P extends BlockPart). */
public interface BlockFamily<P extends BlockPart> {
    String id();
    String blockName(P part);
    byte blockId(P part);
    boolean hasPart(P part);
    boolean isMultiTexture(P part);
    boolean isOpaque(P part);
}
