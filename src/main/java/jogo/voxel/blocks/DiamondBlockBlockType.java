package jogo.voxel.blocks;
import jogo.gameobject.item.DiamondBlockItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

public class DiamondBlockBlockType extends VoxelBlockType {
    public DiamondBlockBlockType() {
        super("diamond_block");
    }

    /** Ao partir bloco de diamante, o jogador recebe um item de bloco de diamante. */
    @Override
    public Item createDrop() {
        return new DiamondBlockItem();
    }
    
}
