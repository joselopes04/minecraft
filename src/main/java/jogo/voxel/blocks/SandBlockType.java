package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SandItem;

/** Bloco de areia: igual a um bloco sólido normal, mas cai quando não tem apoio. */
public class SandBlockType extends VoxelBlockType {
    public SandBlockType() {
        super("sand"); // textura: Textures/sand.png
    }

    @Override
    public boolean hasGravity() {
        return true;
    }

    /** Ao partir areia, o jogador recebe um item de areia. */
    @Override
    public Item createDrop() {
        return new SandItem();
    }
}
