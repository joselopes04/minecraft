package jogo.engine;

import jogo.gameobject.GameObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registo de todos os GameObjects ativos no jogo (jogador, NPCs, ...).
 * Os métodos são sincronizados para poder ser consultado em segurança.
 */
public class GameRegistry {
    private final List<GameObject> objects = new ArrayList<>();

    /** Cria um registo vazio. */
    public GameRegistry() {}

    /**
     * Adiciona um objeto ao registo, se ainda não lá estiver.
     *
     * @param obj objeto a adicionar (ignorado se for null)
     */
    public synchronized void add(GameObject obj) {
        if (obj != null && !objects.contains(obj)) {
            objects.add(obj);
        }
    }

    /**
     * Remove um objeto do registo.
     *
     * @param obj objeto a remover
     */
    public synchronized void remove(GameObject obj) {
        objects.remove(obj);
    }

    /**
     * Devolve uma cópia só de leitura dos objetos registados.
     *
     * @return lista imutável com os objetos registados neste momento
     */
    public synchronized List<GameObject> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(objects));
    }
}

