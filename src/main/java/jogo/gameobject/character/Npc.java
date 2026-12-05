package jogo.gameobject.character;

import jogo.framework.world.WorldQuery;

public abstract class Npc extends Character {
    private float heading; // rotation around Y axis, in radians

    protected Npc(String name) {
        super(name);
    }

    public abstract void updateAI(float tpf, Character player, WorldQuery world);

    public float getHeading() { return heading; }

    protected void setHeading(float heading) { this.heading = heading; }
}