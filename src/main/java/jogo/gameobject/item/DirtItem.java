package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/**
 * Representa um bloco de terra convertido em item ("dirt") que pode ser
 * recolhido, empilhado (até 64), armazenado no inventário e colocado de volta no mundo.
 */
public class DirtItem extends Item {

    /**
     * Cria uma nova instância do item de terra com quantidade 1 (relativa ao bloco a ser ocupado no espaço do inventário).
     */
    public DirtItem() {
        this(1);
    }

    /**
     * Cria uma pilha do item de terra com a quantidade especificada(relativa à quantidade de blocos no espaço do inventário).
     */
    public DirtItem(int quantity) {
        super("dirt", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() {
        return VoxelPalette.DIRT_ID;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new DirtItem(quantity);
    }
}
