package jogo.gameobject.item;

import java.util.Objects;

/**
 * Item sem comportamento próprio (paus, carvão, terra, baú, ...): o tipo diz o nome e o bloco.
 * Segue o mesmo princípio de FamilyItem e ToolItem para evitar uma classe por item.
 */
public class SimpleItem extends Item {

    private static final long serialVersionUID = 1L;

    /** Tipo do item (dá o nome e o bloco). */
    private final SimpleItemType type;

    /**
     * Cria 1 unidade do item.
     *
     * @param type tipo do item
     * @throws NullPointerException se type for null
     */
    public SimpleItem(SimpleItemType type) {
        this(type, 1);
    }

    /**
     * Cria uma pilha do item.
     *
     * @param type tipo do item
     * @param quantity quantidade
     * @throws NullPointerException se type for null
     */
    public SimpleItem(SimpleItemType type, int quantity) {
        super(Objects.requireNonNull(type, "type").itemName(), DEFAULT_MAX_STACK, quantity);
        this.type = type;
    }

    /**
     * Devolve o tipo do item.
     *
     * @return o tipo
     */
    public SimpleItemType getType() {
        return type;
    }

    @Override
    public byte getBlockId() {
        return type.blockId();
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new SimpleItem(type, quantity);
    }
}
