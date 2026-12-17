package jogo.voxel;

/**
 * O que qualquer tipo de madeira tem de saber dizer.
 * Implementada pelo enum {@link WoodType}; os blocos e itens de madeira só dependem desta interface.
 */
public interface Wood {

    /** Prefixo usado nos nomes dos blocos, itens e texturas, ex. "dark_oak". */
    String id();

    /** Índice fixo usado nos ids dos blocos: log = 50 + index, planks = 60 + index, leaves = 70 + index. */
    int index();
}
