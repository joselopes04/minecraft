package jogo.gameobject.item;

/**
 * Base das ferramentas e armaduras: não empilham e gastam-se com o uso.
 * Guarda a durabilidade, que antes estava repetida em ToolItem e ArmorItem (#118).
 */
public abstract class DurableItem extends Item implements Durable {

    private static final long serialVersionUID = 1L;

    /** Durabilidade de um item novo. */
    private final int maxDurability;
    /** Durabilidade que ainda resta. */
    private int durability;

    /**
     * Cria um item com durabilidade.
     *
     * @param name          nome do item (e da textura)
     * @param quantity      quantidade (no máximo 1: estes itens não empilham, como no Minecraft)
     * @param maxDurability durabilidade máxima
     * @param durability    durabilidade atual, limitada entre 0 e o máximo
     */
    protected DurableItem(String name, int quantity, int maxDurability, int durability) {
        super(name, 1, quantity);
        this.maxDurability = maxDurability;
        this.durability = Math.max(0, Math.min(durability, maxDurability));
    }

    /** {@inheritDoc} */
    @Override
    public int getDurability() {
        return durability;
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxDurability() {
        return maxDurability;
    }

    /** {@inheritDoc} */
    @Override
    public float getDurabilityRatio() {
        return maxDurability > 0 ? (float) durability / maxDurability : 0f;
    }

    /**
     * Gasta durabilidade (ferramenta: ao partir um bloco ou atacar; armadura: ao receber dano).
     *
     * @param amount quanto gastar
     * @return true se o item partiu (durabilidade chegou a 0)
     */
    @Override
    public boolean consumeDurability(int amount) {
        if (amount <= 0) return false;
        durability = Math.max(0, durability - amount);
        return durability == 0;
    }

    /**
     * Diz se o item já partiu.
     *
     * @return true se a durabilidade chegou a 0
     */
    public boolean isBroken() {
        return durability <= 0;
    }
}
