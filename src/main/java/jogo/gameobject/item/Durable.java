package jogo.gameobject.item;

/** Item que se gasta com o uso (ferramentas e armaduras). */
public interface Durable {
    /** @return durabilidade atual */
    int getDurability();

    /** @return durabilidade máxima */
    int getMaxDurability();

    /** @return durabilidade atual / máxima, entre 0 e 1 */
    float getDurabilityRatio();

    /**
     * Gasta durabilidade.
     *
     * @param amount quanto gastar
     * @return true se o item partiu
     */
    boolean consumeDurability(int amount);
}
