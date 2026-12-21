package jogo.gameobject.character;

public class BabyZombie extends Zombie {

    public static final int ATTACK_DAMAGE = 5;
    private static final float ATTACK_COOLDOWN = 0.8f;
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