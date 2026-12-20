package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ToolMaterial e ToolType
 * (ex.: wood_pickaxe, stone_pickaxe, wood_sword, stone_sword).
 * Segue o mesmo princípio de FamilyItem<P> para evitar classes repetidas por ferramenta.
 */
public class ToolItem extends Item {

    private final ToolMaterial material;
    private final ToolType type;

    public ToolItem(ToolMaterial material, ToolType type) {
        this(material, type, 1);
    }

    public ToolItem(ToolMaterial material, ToolType type, int quantity) {
        // Ferramentas não empilham (maxStack = 1), como no Minecraft.
        // O nome segue o padrão "<material>_<tipo>" para reutilizar as texturas em Textures/Items/.
        super(material.id() + "_" + type.suffix(), 1, quantity);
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
    public float get() {
        return material.baseDamage() + type.bonusDamage();
    }

    /** Velocidade de mineração (útil para picaretas). */
    public float getMiningSpeed() {
        return material.miningSpeed();
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ToolItem(material, type, quantity);
    }
}
