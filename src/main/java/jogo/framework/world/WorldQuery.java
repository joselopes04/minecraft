package jogo.framework.world;

/**
 * Interface para consulta de informações do mundo: a altura do terreno e onde há blocos sólidos.
 */
public interface WorldQuery {
    /**
     * Devolve a altura do chão na coluna (x, z).
     *
     * @param x coordenada x do bloco
     * @param z coordenada z do bloco
     * @return y do bloco sólido mais alto da coluna
     */
    int getGroundHeight(int x, int z);

    /**
     * Diz se o bloco na posição dada é sólido.
     *
     * @param x coordenada X do bloco
     * @param y coordenada Y do bloco
     * @param z coordenada Z do bloco
     * @return {@code true} se for sólido; por omissão {@code false} (mundo sem obstáculos)
     */
    default boolean isSolid(int x, int y, int z) {
        return false;
    }
}