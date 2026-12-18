package jogo.voxel;

/** Família da madeira: P = WoodPart. Guarda as regras próprias da madeira. */
public interface Wood extends BlockFamily<WoodPart> {
    /** Índice fixo usado nos ids dos blocos (ver VoxelPalette). */
    int index();

    /** Ex. BIRCH + PLANKS -> "birch_planks". */
    @Override
    default String blockName(WoodPart part) { return id() + "_" + part.suffix(); }

    @Override
    default byte blockId(WoodPart part) { return VoxelPalette.woodId(this, part); }

    /** Só o tronco tem _top/_side. */
    @Override
    default boolean isMultiTexture(WoodPart part) { return part == WoodPart.LOG; }

    /** As folhas são transparentes. */
    @Override
    default boolean isOpaque(WoodPart part) { return part != WoodPart.LEAVES; }
}
