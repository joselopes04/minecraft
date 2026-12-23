package jogo.gameobject.character;

import jogo.config.WorldConfig;
import jogo.gameobject.GameObject;

/**
 * Personagem com vida: jogador e NPCs. Trata do dano, da cura, da morte,
 * do dano da lava e dos pedidos de knockback (aplicados depois pela física).
 */
public abstract class Character extends GameObject {

    /** Vida máxima. */
    private int maxHealth;
    /** Vida atual, entre 0 e maxHealth. */
    private int health;

    /**
     * Cria a personagem com a vida cheia.
     *
     * @param name nome da personagem
     * @param maxHealth vida máxima (e inicial)
     */
    protected Character(String name, int maxHealth) {
        super(name);
        this.maxHealth = maxHealth;
        this.health = this.maxHealth;
    }

    /**
     * Devolve a vida atual.
     *
     * @return vida entre 0 e a vida máxima
     */
    public int getHealth() { return health; }

    /**
     * Muda a vida (limitada a [0, vida máxima]); chama {@link #onDeath()} se chegar a 0.
     *
     * @param health nova vida
     */
    public void setHealth(int health) { 
        this.health = Math.max(0, Math.min(health, maxHealth));
        if (this.health == 0) {
            onDeath();
        }
    }

    /**
     * Diz se a personagem ainda tem vida.
     *
     * @return true se a vida for maior que 0
     */
    public boolean isAlive() {
        return health > 0;
    }

    /**
     * Diz se a personagem morreu.
     *
     * @return true se a vida for 0
     */
    public boolean isDead() {
        return health <= 0;
    }

    /**
     * Tira vida (sem efeito se já estiver morta ou se amount não for positivo).
     *
     * @param amount dano a sofrer
     */
    public void takeDamage(int amount) {
        if (amount <= 0 || isDead()) return;
        setHealth(health - amount);
    }

    /**
     * Cura (sem efeito se já estiver morta ou se amount não for positivo).
     *
     * @param amount vida a recuperar
     */
    public void heal(int amount) {
        if (amount <= 0 || isDead()) return;
        setHealth(health + amount);
    }

    /**
     * Devolve a vida máxima.
     *
     * @return a vida máxima
     */
    public int getMaxHealth() { return maxHealth; }

    /** Chamado quando a vida chega a 0; por omissão não faz nada. */
    protected void onDeath() {}

    /** Tempo até a lava poder voltar a queimar (segundos). */
    private float lavaCooldown = 0f;

    /**
     * Chamar uma vez por frame: dentro de lava, perde vida ao entrar e depois a intervalos regulares.
     *
     * @param inLava true se a personagem está dentro de lava neste frame
     * @param tpf tempo do frame, em segundos
     */
    public void updateLavaDamage(boolean inLava, float tpf) {
        lavaCooldown = Math.max(0f, lavaCooldown - tpf); // também desce fora da lava: entrar e sair não queima mais
        if (!inLava || lavaCooldown > 0f || isDead()) return;
        lavaCooldown = WorldConfig.Lava.DAMAGE_INTERVAL;
        takeDamage(WorldConfig.Lava.DAMAGE);
        if (isAlive()) onHit();
    }
    
    /** true se há um pedido de knockback ainda por aplicar. */
    private boolean knockbackPending = false;
    /** Direção (normalizada) do último knockback. */
    private float knockbackDirX, knockbackDirZ;
    /** Velocidades horizontal e vertical do último knockback (m/s). */
    private float knockbackHorizontal, knockbackVertical;

    /**
     * Dano + knockback numa direção (ex.: para onde a câmara olha).
     *
     * @param damage dano a sofrer
     * @param dirX componente x da direção do empurrão
     * @param dirZ componente z da direção do empurrão
     * @param horizontalForce velocidade horizontal do empurrão (m/s)
     * @param verticalForce velocidade vertical do empurrão (m/s)
     */
    public void hit(int damage, float dirX, float dirZ, float horizontalForce, float verticalForce) {
        takeDamage(damage);
        if (!isAlive()) return;
        onHit();
        applyKnockback(dirX, dirZ, horizontalForce, verticalForce);
    }

    /** Chamado quando leva dano e sobrevive (ex.: para tocar um som); por omissão não faz nada. */
    protected void onHit() {}

    /**
     * Guarda um pedido de knockback numa direção (normalizada aqui).
     *
     * @param dirX componente x da direção (não precisa de estar normalizada)
     * @param dirZ componente z da direção (não precisa de estar normalizada)
     * @param horizontalForce velocidade horizontal do empurrão (m/s)
     * @param verticalForce velocidade vertical do empurrão (m/s)
     */
    public void applyKnockback(float dirX, float dirZ, float horizontalForce, float verticalForce) {
        float len = (float) Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (len < 0.0001f) { // sem direção: escolhe uma qualquer
            dirX = 0f;
            dirZ = 1f;
            len = 1f;
        }
        knockbackDirX = dirX / len;
        knockbackDirZ = dirZ / len;
        knockbackHorizontal = horizontalForce;
        knockbackVertical = verticalForce;
        knockbackPending = true;
    }

    /**
     * Knockback para longe de quem atacou.
     *
     * @param fromX x de quem atacou
     * @param fromZ z de quem atacou
     * @param horizontalForce velocidade horizontal do empurrão (m/s)
     * @param verticalForce velocidade vertical do empurrão (m/s)
     */
    public void knockbackFrom(float fromX, float fromZ, float horizontalForce, float verticalForce) {
        applyKnockback(position.x - fromX, position.z - fromZ, horizontalForce, verticalForce);
    }

    /**
     * Lê e limpa o pedido de knockback pendente.
     *
     * @return true uma vez por pedido (a física aplica então o empurrão)
     */
    public boolean consumeKnockback() {
        boolean k = knockbackPending;
        knockbackPending = false;
        return k;
    }

    /**
     * Direção X do último knockback.
     *
     * @return componente x (normalizada) da direção
     */
    public float getKnockbackDirX() { return knockbackDirX; }

    /**
     * Direção Z do último knockback.
     *
     * @return componente z (normalizada) da direção
     */
    public float getKnockbackDirZ() { return knockbackDirZ; }

    /**
     * Força horizontal do último knockback.
     *
     * @return velocidade horizontal (m/s)
     */
    public float getKnockbackHorizontal() { return knockbackHorizontal; }

    /**
     * Força vertical do último knockback.
     *
     * @return velocidade vertical (m/s)
     */
    public float getKnockbackVertical() { return knockbackVertical; }
}
