package jogo.gameobject.item;


public class CoalItem extends Item {
    public CoalItem() { this(1); }

    public CoalItem(int quantity) {
        super("coal", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new CoalItem(quantity); }
}
