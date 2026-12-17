package jogo.voxel;

/**
 * O que qualquer tipo de madeira tem de saber dizer.
 * É interface (e não superclasse) porque é implementada pelo enum {@link WoodType}:
 * um enum já estende java.lang.Enum e não pode estender mais nenhuma classe.
 * Herda de {@link BlockMaterial}, por isso usa o bloco e o item genéricos.
 */
public interface Wood extends BlockMaterial<WoodPart> {

    /** Ex. BIRCH + PLANKS -> "birch_planks". */
    @Override
    default String blockName(WoodPart part) {
        return id() + "_" + part.suffix();
    }

    @Override
    default byte blockId(WoodPart part) {
        return VoxelPalette.woodId(this, part);
    }

    /** Só o tronco tem topo e lado diferentes (birch_log_top.png, birch_log_side.png). */
    @Override
    default boolean isMultiTexture(WoodPart part) {
        return part == WoodPart.LOG;
    }

    /** As folhas têm fundo transparente. */
    @Override
    default boolean isOpaque(WoodPart part) {
        return part != WoodPart.LEAVES;
    }
}
