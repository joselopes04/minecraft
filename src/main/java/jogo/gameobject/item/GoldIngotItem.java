package jogo.gameobject.item;

public class GoldIngotItem extends Item {
    public GoldIngotItem() { this(1); }

    public GoldIngotItem(int quantity) {
        super("gold_ingot", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new GoldIngotItem(quantity); }
}
