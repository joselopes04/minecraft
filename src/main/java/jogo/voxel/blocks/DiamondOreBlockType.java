package jogo.voxel.blocks;
import jogo.gameobject.item.DiamondOreItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;


public class DiamondOreBlockType extends VoxelBlockType {
    public DiamondOreBlockType() {
        super("diamond_ore");
    }

    /** Ao partir bloco de minério de diamante, o jogador recebe um item de minério de diamante. */
    @Override
    public Item createDrop() {
        return new DiamondOreItem();
    }
}
