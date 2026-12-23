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

    /** Material da ferramenta (madeira, pedra, ...). */
    private final ToolMaterial material;
    /** Tipo de ferramenta (picareta, espada, ...). */
    private final ToolType type;

    /**
     * Cria uma ferramenta nova (1 unidade, durabilidade máxima).
     *
     * @param material material da ferramenta
     * @param type tipo de ferramenta
     */
    public ToolItem(ToolMaterial material, ToolType type) {
        this(material, type, 1, material.maxDurability());
    }

    /**
     * Cria ferramentas novas com a durabilidade máxima.
     *
     * @param material material da ferramenta
     * @param type tipo de ferramenta
     * @param quantity quantidade
     */
    public ToolItem(ToolMaterial material, ToolType type, int quantity) {
        this(material, type, quantity, material.maxDurability());
    }

    /**
     * Cria ferramentas com a durabilidade indicada (ex.: ao copiar ou carregar).
     *
     * @param material material da ferramenta
     * @param type tipo de ferramenta
     * @param quantity quantidade
     * @param durability durabilidade atual
     */
    public ToolItem(ToolMaterial material, ToolType type, int quantity, int durability) {
        // O nome segue o padrão "<material>_<tipo>" para reutilizar as texturas em Textures/Items/.
        super(material.id() + "_" + type.suffix(), quantity, material.maxDurability(), durability);
        this.material = material;
        this.type = type;
    }

    /**
     * Devolve o material da ferramenta.
     *
     * @return o material
     */
    public ToolMaterial getMaterial() {
        return material;
    }

    /**
     * Devolve o tipo de ferramenta.
     *
     * @return o tipo
     */
    public ToolType getType() {
        return type;
    }

    /**
     * Dano total ao atacar com esta ferramenta.
     *
     * @return dano base do material + bónus do tipo
     */
    public float getDamage() {
        return material.baseDamage() + type.bonusDamage();
    }

    /**
     * Velocidade de mineração (útil para picaretas).
     *
     * @return a velocidade do material
     */
    public float getMiningSpeed() {
        return material.miningSpeed();
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ToolItem(material, type, quantity, getDurability());
    }
}
