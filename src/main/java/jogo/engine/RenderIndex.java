package jogo.engine;

import com.jme3.scene.Spatial;
import jogo.gameobject.GameObject;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Índice que liga cada Spatial desenhado na cena ao GameObject que representa.
 * Usa um WeakHashMap, para não impedir que spatials removidos da cena sejam libertados.
 */
public class RenderIndex {
    private final Map<Spatial, GameObject> bySpatial = new WeakHashMap<>();

    /** Cria um índice vazio. */
    public RenderIndex() {}

    /**
     * Associa um spatial ao seu GameObject.
     *
     * @param spatial nó ou geometria da cena (ignorado se for null)
     * @param obj objeto do jogo representado (ignorado se for null)
     */
    public synchronized void register(Spatial spatial, GameObject obj) {
        if (spatial != null && obj != null) bySpatial.put(spatial, obj);
    }

    /**
     * Remove a associação de um spatial.
     *
     * @param spatial spatial a remover do índice
     */
    public synchronized void unregister(Spatial spatial) {
        if (spatial != null) bySpatial.remove(spatial);
    }

    /**
     * Procura o GameObject registado exatamente para este spatial.
     *
     * @param spatial spatial a procurar
     * @return o GameObject associado, ou null se não houver
     */
    public synchronized GameObject lookup(Spatial spatial) {
        return bySpatial.get(spatial);
    }

    /**
     * GameObject dono do spatial: sobe pelos pais até encontrar um registado
     * (o raio acerta numa geometria do modelo, mas quem está registado é o nó do topo).
     *
     * @param spatial spatial atingido (por exemplo, por um raio)
     * @return o GameObject do primeiro antepassado registado, ou null se não houver
     */
    public synchronized GameObject lookupHierarchy(Spatial spatial) {
        for (Spatial cur = spatial; cur != null; cur = cur.getParent()) {
            GameObject obj = bySpatial.get(cur);
            if (obj != null) return obj;
        }
        return null;
    }
}

