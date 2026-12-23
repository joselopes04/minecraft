package jogo.gameobject.character;

import static jogo.config.MobConfig.BabyZombie.*;

public class BabyZombie extends Zombie {

    public BabyZombie() {
        super("Baby Zombie", ATTACK_DAMAGE, ATTACK_COOLDOWN); // mais fraco, mas ataca mais depressa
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

    /** {@inheritDoc} Redefine o de Zombie, senão o save recriava-o como zombie adulto. */
    @Override
    public NpcKind getKind() { return NpcKind.BABY_ZOMBIE; }

}