package jogo.voxel.blocks;
import jogo.gameobject.item.EmeraldBlockItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

public class EmeraldBlockBlockType extends VoxelBlockType {
    public EmeraldBlockBlockType() {
        super("emerald_block");
    }

    /** Ao partir bloco de esmeralda, o jogador recebe um item de bloco de esmeralda. */
    @Override
    public Item createDrop() {
        return new EmeraldBlockItem();
    }
    
}
