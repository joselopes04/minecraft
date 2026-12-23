package jogo.gameobject.item;

/**
 * Item único que representa qualquer combinação de ArmorMaterial e ArmorType
 * (ex.: iron_helmet, diamond_chestplate). A durabilidade fica em DurableItem.
 */
public class ArmorItem extends DurableItem {

    // 2: a durabilidade passou para DurableItem (#118); saves antigos dão "versão incompatível" em vez de durabilidade 0
    private static final long serialVersionUID = 2L;

    private final ArmorMaterial material;
    private final ArmorType type;

    public ArmorItem(ArmorMaterial material, ArmorType type) {
        this(material, type, 1, type.maxDurability(material));
    }

    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity) {
        this(material, type, quantity, type.maxDurability(material));
    }

    public ArmorItem(ArmorMaterial material, ArmorType type, int quantity, int durability) {
        super(material.id() + "_" + type.suffix(), quantity, type.maxDurability(material), durability);
        this.material = material;
        this.type = type;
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

    @Override
    public Item copyWithQuantity(int quantity) {
        return new ArmorItem(material, type, quantity, getDurability());
    }
}
