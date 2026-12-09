package jogo.gameobject.item;

public class StoneSwordItem extends Item {

    public StoneSwordItem() {
        this(1);
    }

    public StoneSwordItem(int quantity) {
        super("stone_sword", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int qty) {
        return new StoneSwordItem(qty);
    }
}