package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ToolMaterial e ToolType
 * (ex.: wood_pickaxe, stone_pickaxe, wood_sword, stone_sword).
 * Segue o mesmo princípio de FamilyItem<P> para evitar classes repetidas por ferramenta.
 */
public class ToolItem extends Item {

    private static final long serialVersionUID = 1L;

    private final ToolMaterial material;
    private final ToolType type;
    private final int maxDurability;
    private int durability;

    public ToolItem(ToolMaterial material, ToolType type) {
        this(material, type, 1, material.maxDurability());
    }

    public ToolItem(ToolMaterial material, ToolType type, int quantity) {
        this(material, type, quantity, material.maxDurability());
    }

    public ToolItem(ToolMaterial material, ToolType type, int quantity, int durability) {
        // Ferramentas não empilham (maxStack = 1), como no Minecraft.
        // O nome segue o padrão "<material>_<tipo>" para reutilizar as texturas em Textures/Items/.
        super(material.id() + "_" + type.suffix(), 1, quantity);
        this.material = material;
        this.type = type;
        this.maxDurability = material.maxDurability();
        this.durability = Math.max(0, Math.min(durability, maxDurability));
    }

    public ToolMaterial getMaterial() {
        return material;
    }

    public ToolType getType() {
        return type;
    }

    /** Dano total ao atacar com esta ferramenta. */
    public float getDamage() {
        return material.baseDamage() + type.bonusDamage();
    }

    /** Velocidade de mineração (útil para picaretas). */
    public float getMiningSpeed() {
        return material.miningSpeed();
    }

    public int getDurability() {
        return durability;
    }

    public int getMaxDurability() {
        return maxDurability;
    }

    /** Percentagem restante (0.0 a 1.0), útil para desenhar uma barra de durabilidade na HUD. */
    public float getDurabilityRatio() {
        return maxDurability > 0 ? (float) durability / maxDurability : 0f;
    }

    /**
     * Gasta durabilidade ao partir um bloco ou atacar.
     * @return true se a ferramenta partiu (durabilidade chegou a 0).
     */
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
        return new ToolItem(material, type, quantity, durability);
    }
}
