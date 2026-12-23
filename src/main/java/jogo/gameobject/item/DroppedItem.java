package jogo.gameobject.item;

import jogo.config.WorldConfig;
import jogo.framework.math.Vec3;

/** Item largado no chão: só dados e física simples. O visual (Spatial) fica no WorldAppState. */
public class DroppedItem {
    private static final float GRAVITY = 18f;          // queda do item (m/s²)
    private static final float SPIN_SPEED = 1.5f;      // rotação em rad/s
    private static final float PICKUP_DELAY = 0.5f;    // segundos até se poder apanhar
    private static final float FLOAT_HEIGHT = 0.25f;   // altura acima do chão

    private final Item item;
    private final Vec3 position;
    private final Vec3 velocity;
    private float age = 0f;
    private float yaw = 0f;

    public DroppedItem(Item item, Vec3 position, Vec3 initialVelocity) {
        this.item = item;
        // Cópias: quem chama pode continuar a mexer nos Vec3 que passou sem mover o item
        this.position = new Vec3(position.x, position.y, position.z);
        this.velocity = new Vec3(initialVelocity.x, initialVelocity.y, initialVelocity.z);
    }

    /** Recria um item vindo do save, com a idade que já tinha (para o tempo de vida não recomeçar). */
    public DroppedItem(Item item, Vec3 position, Vec3 initialVelocity, float age) {
        this(item, position, initialVelocity);
        this.age = age;
    }

    public void update(float tpf, float groundY) {
        age += tpf;
        // Gravidade simples
        velocity.y -= GRAVITY * tpf;
        position.x += velocity.x * tpf;
        position.y += velocity.y * tpf;
        position.z += velocity.z * tpf;

        if (position.y <= groundY + FLOAT_HEIGHT) {
            position.y = groundY + FLOAT_HEIGHT;
            velocity.set(0, 0, 0);
            // Efeito de flutuar suavemente
            position.y += (float) Math.sin(age * 3f) * 0.05f;
        }

        yaw = (float) ((yaw + tpf * SPIN_SPEED) % (2 * Math.PI));
    }

    public boolean canPickup() { return age >= PICKUP_DELAY; }

    /** @return true quando o item já passou o tempo de vida e deve desaparecer */
    public boolean isExpired() { return age >= WorldConfig.Items.DESPAWN_SECONDS; }

    /**
     * Junta a pilha de other a esta, se forem do mesmo item e estiverem a menos de MERGE_DIST.
     * Passam as unidades que cabem; esta pilha fica com a idade mais nova das duas.
     *
     * @param other o outro item no chão
     * @return true se other ficou vazio e deve ser removido
     */
    public boolean mergeFrom(DroppedItem other) {
        if (other == this || !item.canStackWith(other.item)) return false;
        float d = WorldConfig.Items.MERGE_DIST;
        if (position.distSq(other.position) > d * d) return false;
        int moved = Math.min(other.item.getQuantity(), item.getMaxStackSize() - item.getQuantity());
        if (moved <= 0) return false;
        item.addQuantity(moved);
        other.item.addQuantity(-moved);
        age = Math.min(age, other.age);
        return other.item.getQuantity() == 0;
    }

    /** @return segundos desde que o item foi largado (só conta enquanto a coluna está carregada) */
    public float getAge() { return age; }

    public Item getItem()     { return item; }

    /**
     * Devolve a posição do item.
     *
     * @return uma cópia da posição; alterá-la não move o item
     */
    public Vec3 getPosition() { return new Vec3(position.x, position.y, position.z); }

    /** Rotação à volta do eixo Y, em radianos (o WorldAppState aplica-a ao visual). */
    public float getYaw()     { return yaw; }
}
