package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/**
 * Representa um bloco de terra convertido em item ("dirt") que pode ser
 * recolhido, empilhado (até 64), armazenado no inventário e colocado de volta no mundo.
 */
public class GrassItem extends Item {

    /**
     * Cria uma nova instância do item de grama/relva com quantidade 1 (relativa ao bloco a ser ocupado no espaço do inventário).
     */
    public GrassItem() {
        this(1);
    }

    /**
     * Cria uma pilha do item de grama/relva com a quantidade especificada (relativa à quantidade de blocos no espaço do inventário).
     */
    public GrassItem(int quantity) {
        super("grass", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.GRASS_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new GrassItem(quantity);
    }
}
