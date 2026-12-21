package jogo.gameobject.item;

public class CharcoalItem extends Item {
    public CharcoalItem() { this(1); }

    public CharcoalItem(int quantity) {
        super("charcoal", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int quantity) { return new CharcoalItem(quantity); }
}
