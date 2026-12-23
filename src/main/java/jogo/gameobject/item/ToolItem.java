package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ToolMaterial e ToolType
 * (ex.: wood_pickaxe, stone_pickaxe, wood_sword, stone_sword).
 * Segue o mesmo princípio de {@code FamilyItem<P>} para evitar classes repetidas por ferramenta.
 * A durabilidade fica em DurableItem.
 */
public class ToolItem extends DurableItem {

    // 2: a durabilidade passou para DurableItem (#118); saves antigos dão "versão incompatível" em vez de durabilidade 0
    private static final long serialVersionUID = 2L;

    private final ToolMaterial material;
    private final ToolType type;

    public ToolItem(ToolMaterial material, ToolType type) {
        this(material, type, 1, material.maxDurability());
    }

    public ToolItem(ToolMaterial material, ToolType type, int quantity) {
        this(material, type, quantity, material.maxDurability());
    }

    public ToolItem(ToolMaterial material, ToolType type, int quantity, int durability) {
        // O nome segue o padrão "<material>_<tipo>" para reutilizar as texturas em Textures/Items/.
        super(material.id() + "_" + type.suffix(), quantity, material.maxDurability(), durability);
        this.material = material;
        this.type = type;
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

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ToolItem(material, type, quantity, getDurability());
    }
}
