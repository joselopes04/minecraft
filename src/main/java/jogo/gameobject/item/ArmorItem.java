package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ArmorMaterial e ArmorType
 * (ex.: iron_helmet, diamond_chestplate).
 */
public class ArmorItem extends Item implements Durable {

    private static final long serialVersionUID = 1L;

    private final ArmorMaterial material;
    private final ArmorType type;
    private final int maxDurability;
    private int durability;

    public ArmorItem(ArmorMaterial material, ArmorType type) {
        this(material, type, 1, type.maxDurability(material));
    }

    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity) {
        this(material, type, quantity, type.maxDurability(material));
    }

    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity, int durability) {
        // Armaduras não empilham (maxStack = 1), como no Minecraft.
        super(material.id() + "_" + type.suffix(), 1, quantity);
        this.material = material;
        this.type = type;
        this.maxDurability = type.maxDurability(material);
        this.durability = Math.max(0, Math.min(durability, maxDurability));
    }

    public ArmorMaterial getMaterial() {
        return material;
    }

    public ArmorType getType() {
        return type;
    }

    /** Redução de dano oferecida por esta peça de armadura. */
    public float getDamageReduction() {
        return type.baseDamageReduction() * material.defenseMultiplier();
    }

    /** {@inheritDoc} */
    @Override
    public int getDurability() {
        return durability;
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxDurability() {
        return maxDurability;
    }

    /** {@inheritDoc} */
    @Override
    public float getDurabilityRatio() {
        return maxDurability > 0 ? (float) durability / maxDurability : 0f;
    }

    /**
     * Gasta durabilidade quando o jogador recebe dano.
     *
     * @param amount quanto gastar
     * @return true se a peça partiu (durabilidade chegou a 0).
     */
    @Override
    public boolean consumeDurability(int amount) {
        if (amount <= 0) return false;
        durability = Math.max(0, durability - amount);
        return durability == 0;
    }

    public boolean isBroken() {
        return durability <= 0;
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ArmorItem(material, type, quantity, durability);
    }
}
