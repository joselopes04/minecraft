package jogo.gameobject.character;

import jogo.interaction.InteractionContext;

/** Cão: vagueia até o jogador interagir com ele; depois segue o jogador. */
public class Dog extends Ally {

    public enum Sound {
        NONE, BARK, ANGRY_BARK, CRY
    }

    private Sound pendingSound = Sound.NONE;

    public Dog() {
        super("Dog", 80);
    }

    // Tocar o som do cão
    public Sound consumeSound() {
        Sound sound = pendingSound;
        pendingSound = Sound.NONE;
        return sound;
    }

    @Override
    protected void onDeath() {
        super.onDeath();
        pendingSound = Sound.NONE;
    }

    @Override
    protected void onInteract(InteractionContext ctx) {
        pendingSound = Sound.BARK;
    }

    @Override
    protected void onStartFollowing() {
        pendingSound = Sound.BARK;
    }

    @Override
    protected void onHit() {
        pendingSound = Sound.CRY;
    }
}
