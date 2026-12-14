package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.Wood;
import jogo.voxel.WoodPart;

/**
 * Item de qualquer bloco de madeira (tronco, tábuas ou folhas de qualquer tipo de madeira).
 * O nome é igual ao das antigas classes (ex. "birch_planks"), por isso a textura
 * (Textures/Items/birch_planks.png), o empilhamento e as receitas continuam a funcionar.
 */
public class WoodItem extends Item {
    private final Wood wood;
    private final WoodPart part;

    public WoodItem(Wood wood, WoodPart part) {
        this(wood, part, 1);
    }

    public WoodItem(Wood wood, WoodPart part, int quantity) {
        super(wood.id() + "_" + part.suffix(), DEFAULT_MAX_STACK, quantity);
        this.wood = wood;
        this.part = part;
    }

    public Wood getWood() { return wood; }
    public WoodPart getPart() { return part; }

    @Override
    public byte getBlockId() {
        return VoxelPalette.woodId(wood, part);
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new WoodItem(wood, part, quantity);
    }
}
