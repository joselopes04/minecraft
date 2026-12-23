package jogo.framework.world;

/**
 * Interface para consulta de informações do mundo, como altura do terreno em coordenadas específicas.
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
}