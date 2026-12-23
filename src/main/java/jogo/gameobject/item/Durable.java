package jogo.gameobject.item;

/** Item que se gasta com o uso (ferramentas e armaduras). */
public interface Durable {
    /**
     * Durabilidade que o item ainda tem.
     *
     * @return durabilidade atual
     */
    int getDurability();

    /**
     * Durabilidade de um item novo.
     *
     * @return durabilidade máxima
     */
    int getMaxDurability();

    /**
     * Fração de durabilidade que resta (para a barra do inventário).
     *
     * @return durabilidade atual / máxima, entre 0 e 1
     */
    float getDurabilityRatio();

    /**
     * Gasta durabilidade.
     *
     * @param amount quanto gastar
     * @return true se o item partiu
     */
    boolean consumeDurability(int amount);
}
