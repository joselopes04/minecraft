package jogo.engine;

import com.jme3.scene.Spatial;
import jogo.gameobject.GameObject;

import java.util.Map;
import java.util.WeakHashMap;

public class RenderIndex {
    private final Map<Spatial, GameObject> bySpatial = new WeakHashMap<>();

    public synchronized void register(Spatial spatial, GameObject obj) {
        if (spatial != null && obj != null) bySpatial.put(spatial, obj);
    }

    public synchronized void unregister(Spatial spatial) {
        if (spatial != null) bySpatial.remove(spatial);
    }

    public synchronized GameObject lookup(Spatial spatial) {
        return bySpatial.get(spatial);
    }

    // GameObject dono do spatial: sobe pelos pais até encontrar um registado
    // (o raio acerta numa geometria do modelo, mas quem está registado é o nó do topo)
    public synchronized GameObject lookupHierarchy(Spatial spatial) {
        for (Spatial cur = spatial; cur != null; cur = cur.getParent()) {
            GameObject obj = bySpatial.get(cur);
            if (obj != null) return obj;
        }
        return null;
    }
}

