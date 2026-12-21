package jogo.gameobject.character;

public class BabyZombie extends Zombie {

    private static final float CHASE_SPEED = 4.5f;

    public BabyZombie() {
        super("Baby Zombie");
    }

    @Override
    protected float getChaseSpeed() {
        return CHASE_SPEED;
    }

    @Override
    protected float getWanderSpeed() {
        return super.getWanderSpeed() * 1.5f;
    }

    @Override
    public float getCollisionRadius() {
        return 0.25f;
    }

    @Override
    public String getModelPath() {
        return "Models/babyZombie.gltf";
    }

}