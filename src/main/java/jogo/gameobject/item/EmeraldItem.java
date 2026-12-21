package jogo.gameobject.item;

public class EmeraldItem extends Item {
    public EmeraldItem() { this(1); }

    public EmeraldItem(int quantity) {
        super("emerald", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new EmeraldItem(quantity); }
}
