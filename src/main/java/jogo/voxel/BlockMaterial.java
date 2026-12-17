package jogo.voxel;

/**
 * Uma "família" de blocos com variantes (madeira, pedra, ...).
 * Cada família é um enum de tipos (ex. {@link WoodType}) que implementa esta interface,
 * e um enum de partes P (ex. {@link WoodPart}).
 * O bloco ({@link jogo.voxel.blocks.VariantBlockType}) e o item
 * ({@link jogo.gameobject.item.VariantItem}) são genéricos e servem todas as famílias.
 * Para uma família nova não é preciso criar classes de bloco nem de item.
 *
 * @param <P> o enum das partes desta família (ex. WoodPart); assim não se pode misturar madeira com StonePart
 */
public interface BlockMaterial<P extends Enum<P>> {

    /** Nome base, ex. "dark_oak" ou "granite". */
    String id();

    /** Índice fixo usado nos ids dos blocos (ver VoxelPalette). */
    int index();

    /** Nome do bloco, do item e da textura de uma parte, ex. "birch_planks". */
    String blockName(P part);

    /** Id do bloco desta parte na {@link VoxelPalette}. */
    byte blockId(P part);

    /** Este tipo tem esta parte? Por omissão tem todas. */
    default boolean hasPart(P part) {
        return true;
    }

    /** Se true, a parte usa texturas diferentes por face (_top, _side, ...). */
    default boolean isMultiTexture(P part) {
        return false;
    }

    /** Se false, a parte tem pixels transparentes (ex. folhas). */
    default boolean isOpaque(P part) {
        return true;
    }
}
