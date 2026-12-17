package jogo.gameobject.item;

public class StickItem extends Item {

    public StickItem() {
        this(1);
    }

    public StickItem(int quantity) {
        super("stick", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int qty) {
        return new StickItem(qty);
    }
}