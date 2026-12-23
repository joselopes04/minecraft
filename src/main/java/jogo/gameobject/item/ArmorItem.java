package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ArmorMaterial e ArmorType
 * (ex.: iron_helmet, diamond_chestplate). A durabilidade fica em DurableItem.
 */
public class ArmorItem extends DurableItem {

    // 2: a durabilidade passou para DurableItem (#118); saves antigos dão "versão incompatível" em vez de durabilidade 0
    private static final long serialVersionUID = 2L;

    /** Material da peça (ferro, ouro, diamante). */
    private final ArmorMaterial material;
    /** Tipo de peça (capacete, peitoral, calças, botas). */
    private final ArmorType type;

    /**
     * Cria uma peça nova (1 unidade, durabilidade máxima).
     *
     * @param material material da peça
     * @param type tipo de peça
     */
    public ArmorItem(ArmorMaterial material, ArmorType type) {
        this(material, type, 1, type.maxDurability(material));
    }

    /**
     * Cria peças novas com a durabilidade máxima.
     *
     * @param material material da peça
     * @param type tipo de peça
     * @param quantity quantidade
     */
    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity) {
        this(material, type, quantity, type.maxDurability(material));
    }

    /**
     * Cria peças com a durabilidade indicada (ex.: ao copiar ou carregar).
     *
     * @param material material da peça
     * @param type tipo de peça
     * @param quantity quantidade
     * @param durability durabilidade atual
     */
    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity, int durability) {
        super(material.id() + "_" + type.suffix(), quantity, type.maxDurability(material), durability);
        this.material = material;
        this.type = type;
    }

    /**
     * Devolve o material da peça.
     *
     * @return o material
     */
    public ArmorMaterial getMaterial() {
        return material;
    }

    /**
     * Devolve o tipo de peça.
     *
     * @return o tipo
     */
    public ArmorType getType() {
        return type;
    }

    /**
     * Redução de dano oferecida por esta peça de armadura.
     *
     * @return pontos de dano absorvidos (base da peça * multiplicador do material)
     */
    public float getDamageReduction() {
        return type.baseDamageReduction() * material.defenseMultiplier();
    }

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ArmorItem(material, type, quantity, getDurability());
    }
}
