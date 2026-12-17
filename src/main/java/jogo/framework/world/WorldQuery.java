package jogo.framework.world;

// Interface para consulta de informações do mundo, como altura do terreno em coordenadas específicas.
public interface WorldQuery {
    int getGroundHeight(int x, int z);
}