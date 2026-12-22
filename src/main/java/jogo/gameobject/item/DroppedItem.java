package jogo.gameobject.item;

import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;

public class DroppedItem {
    private final Item item;
    private final Spatial spatial;
    private final Vector3f velocity;
    private float age = 0f;
    private final float pickupDelay = 0.5f;

    public DroppedItem(Item item, Spatial spatial, Vector3f initialVelocity) {
        this.item = item;
        this.spatial = spatial;
        this.velocity = initialVelocity;
    }

    public void update(float tpf, float groundY) {
        age += tpf;
        // Gravidade simples
        velocity.y -= 18f * tpf;
        Vector3f pos = spatial.getLocalTranslation().add(velocity.mult(tpf));

        if (pos.y <= groundY + 0.25f) {
            pos.y = groundY + 0.25f;
            velocity.set(0, 0, 0);
            // Efeito de flutuar suavemente
            pos.y += (float) Math.sin(age * 3f) * 0.05f;
        }

        spatial.setLocalTranslation(pos);
        spatial.rotate(0, tpf * 1.5f, 0);
    }

    public boolean canPickup() {
        return age >= pickupDelay;
    }

    public Item getItem() { return item; }
    public Spatial getSpatial() { return spatial; }
    public Vector3f getPosition() { return spatial.getLocalTranslation(); }
}
