package jogo.gameobject.character;

import java.util.function.Predicate;

import jogo.framework.math.Vec3;

/**
 * Interface para os NPCs procurarem outros NPCs (ex.: o alvo a atacar ou o zombie de quem fugir),
 * sem conhecerem a classe que guarda a lista de NPCs (NpcAppState).
 */
public interface NpcQuery {

    /**
     * NPC vivo mais próximo de 'from' (no plano XZ), do tipo pedido, que passe no filtro
     * e esteja a menos de sqrt(maxDistSq).
     *
     * @param <T> tipo de NPC procurado
     * @param type classe do NPC procurado (ex.: Zombie.class)
     * @param from ponto de onde se mede a distância
     * @param maxDistSq distância máxima, ao quadrado
     * @param filter condição extra que o NPC tem de cumprir
     * @return o NPC mais próximo, ou null se não houver nenhum
     */
    <T extends Npc> T nearest(Class<T> type, Vec3 from, float maxDistSq, Predicate<T> filter);
}
