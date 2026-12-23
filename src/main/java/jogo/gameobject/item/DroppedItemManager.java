package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import jogo.config.WorldConfig;
import jogo.framework.math.Vec3;

/**
 * Os itens largados no chão: criar (com limite), mexer, expirar, juntar pilhas iguais e
 * apanhar. Não conhece o jME: quem desenha é avisado quando um item sai.
 */
public class DroppedItemManager {

    /** O que o gestor precisa de saber do terreno. */
    public interface Terrain {
        /**
         * Diz se a coluna (x, z) já está carregada.
         *
         * @param x coordenada X do mundo (em blocos)
         * @param z coordenada Z do mundo (em blocos)
         * @return true se a coluna já está carregada
         */
        boolean isColumnLoaded(int x, int z);

        /**
         * Diz se a célula tem um bloco (o item pousa em cima dela).
         *
         * @param x coordenada X do mundo (em blocos)
         * @param y coordenada Y do mundo (em blocos)
         * @param z coordenada Z do mundo (em blocos)
         * @return true se a célula não é ar
         */
        boolean hasBlock(int x, int y, int z);
    }

    /** Distância (em blocos) a que o jogador apanha um item. */
    public static final float PICKUP_RADIUS = 1.5f;
    private static final float NO_GROUND = -100f; // sem bloco por baixo: o item continua a cair

    // LinkedHashSet: a ordem de chegada diz qual é o mais antigo
    private final Set<DroppedItem> drops = new LinkedHashSet<>();
    private final Consumer<DroppedItem> onRemoved;
    private float mergeTimer = 0f; // tempo desde a última junção de pilhas iguais

    /**
     * Cria um gestor sem itens.
     *
     * @param onRemoved chamado sempre que um item sai do chão (expirou, foi apanhado, juntado ou substituído) */
    public DroppedItemManager(Consumer<DroppedItem> onRemoved) {
        this.onRemoved = onRemoved;
    }

    /**
     * Põe um item no chão. Com o limite atingido, o mais antigo sai.
     *
     * @param item o item a largar
     * @param pos posição inicial
     * @param velocity velocidade inicial
     * @param age segundos que o item já tinha (maior que 0 quando vem do save)
     * @return o item no chão, ou null se item for null
     */
    public DroppedItem spawn(Item item, Vec3 pos, Vec3 velocity, float age) {
        if (item == null) return null;
        if (drops.size() >= WorldConfig.Items.MAX_DROPPED) {
            Iterator<DroppedItem> oldest = drops.iterator();
            DroppedItem removed = oldest.next();
            oldest.remove();
            onRemoved.accept(removed);
        }
        DroppedItem drop = new DroppedItem(item, pos, velocity, age);
        drops.add(drop);
        return drop;
    }

    /**
     * Avança a física dos itens, tira os que expiraram, dá ao jogador os que estão perto
     * e, de tempos a tempos, junta pilhas iguais.
     *
     * @param tpf       tempo desde o último frame, em segundos
     * @param terrain   o terreno, para saber onde os itens pousam
     * @param playerPos posição de apanhar (o centro do jogador)
     * @param collect   guarda o item no inventário; true se coube todo
     */
    public void update(float tpf, Terrain terrain, Vec3 playerPos, Predicate<Item> collect) {
        Iterator<DroppedItem> it = drops.iterator();
        while (it.hasNext()) {
            DroppedItem drop = it.next();
            if (updateOne(drop, tpf, terrain, playerPos, collect)) {
                it.remove();
                onRemoved.accept(drop);
            }
        }
        mergeTimer += tpf;
        if (mergeTimer >= WorldConfig.Items.MERGE_INTERVAL) {
            mergeTimer = 0f;
            mergeNearby();
        }
    }

    /**
     * Atualiza um item.
     *
     * @return true se o item deve sair do chão
     */
    private static boolean updateOne(DroppedItem drop, float tpf, Terrain terrain, Vec3 playerPos,
            Predicate<Item> collect) {
        Vec3 p = drop.getPosition();
        int bx = (int) Math.floor(p.x);
        int by = (int) Math.floor(p.y - 0.3f);
        int bz = (int) Math.floor(p.z);
        if (!terrain.isColumnLoaded(bx, bz)) return false; // sem terreno ainda: fica parado até a coluna carregar
        if (drop.isExpired()) return true; // passou o tempo de vida
        float groundY = terrain.hasBlock(bx, by, bz) ? (by + 1f) : NO_GROUND;

        drop.update(tpf, groundY);
        p = drop.getPosition(); // getPosition() copia: lê de novo depois de mexer o item
        return drop.canPickup() && p.distSq(playerPos) <= PICKUP_RADIUS * PICKUP_RADIUS
                && collect.test(drop.getItem());
    }

    /** Junta pilhas iguais próximas numa só (como no Minecraft); as que ficam vazias saem. */
    private void mergeNearby() {
        List<DroppedItem> list = new ArrayList<>(drops);
        for (int i = 0; i < list.size(); i++) {
            DroppedItem a = list.get(i);
            if (!drops.contains(a)) continue; // já foi absorvido por outro
            for (int j = i + 1; j < list.size(); j++) {
                DroppedItem b = list.get(j);
                if (drops.contains(b) && a.mergeFrom(b)) {
                    drops.remove(b);
                    onRemoved.accept(b);
                }
            }
        }
    }

    /**
     * Devolve os itens no chão.
     *
     * @return os itens, do mais antigo para o mais novo (só leitura)
     */
    public Collection<DroppedItem> getDrops() {
        return Collections.unmodifiableSet(drops);
    }

    /** Tira todos os itens sem avisar (ao fechar o mundo). */
    public void clear() {
        drops.clear();
        mergeTimer = 0f;
    }
}
