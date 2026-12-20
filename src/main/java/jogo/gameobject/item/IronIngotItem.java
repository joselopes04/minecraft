package jogo.gameobject.item;

public class IronIngotItem extends Item {
    public IronIngotItem() { this(1); }

    public IronIngotItem(int quantity) {
        super("iron_ingot", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new IronIngotItem(quantity); }
}
