package jogo.gameobject.item;

public class StonePickaxeItem extends Item {

    public StonePickaxeItem() {
        this(1);
    }

    public StonePickaxeItem(int quantity) {
        super("stone_pickaxe", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public Item copyWithQuantity(int qty) {
        return new StonePickaxeItem(qty);
    }
}