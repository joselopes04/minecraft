package jogo.gameobject.item;

public class DiamondItem extends Item {
    public DiamondItem() { this(1); }

    public DiamondItem(int quantity) {
        super("diamond", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new DiamondItem(quantity); }
}
