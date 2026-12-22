package jogo.gameobject.character;

import jogo.gameobject.item.ArmorItem;
import jogo.gameobject.item.ChestItem;
import jogo.gameobject.item.CraftingTableItem;
import jogo.gameobject.item.DiamondItem;
import jogo.gameobject.item.FamilyItem;
import jogo.gameobject.item.FurnaceItem;
import jogo.gameobject.item.GravelItem;
import jogo.gameobject.item.IronIngotItem;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SandItem;
import jogo.inventory.Container;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;
import jogo.voxel.OrePart;
import jogo.voxel.OreType;

/**
 * Entidade lógica do jogador.
 * Mantém o estado de jogabilidade, incluindo a hotbar, o inventário pessoal
 * e o contentor atualmente aberto.
 */
public class Player extends Character {

    /**
     * Número de compartimentos da barra de acesso rápido (hotbar), estilo
     * Minecraft.
     */
    public static final int HOTBAR_SIZE = 9;

    /**
     * Referência para o contentor que o jogador está atualmente a aceder (ex: baú
     * ou inventário pessoal).
     * Se null, o jogador não tem qualquer inventário aberto.
     */
    private Container openContainer;

    /**
     * Barra de acesso rápido (hotbar) do jogador com 9 slots.
     */
    private final Container hotbar = new Container("Hotbar", HOTBAR_SIZE);

    /**
     * Índice do slot atualmente selecionado na hotbar (0 a HOTBAR_SIZE - 1).
     */
    private int selectedSlot = 0;

    public static final String INVENTORY_TITLE = "Inventário";
    public static final int INV_SIZE = 27; // Slots 0..26
    public static final int CRAFT_GRID_START = 27; // Slots 27, 28, 29, 30 (grelha 2x2)
    public static final int CRAFT_RESULT_SLOT = 31; // Slot 31 (resultado)
    public static final int ARMOR_SLOT_START = 32; // Slots 32..35 (armadura)
    public static final int HELMET_SLOT = 32;
    public static final int CHESTPLATE_SLOT = 33;
    public static final int LEGGINGS_SLOT = 34;
    public static final int BOOTS_SLOT = 35;
    public static final int PERSONAL_INV_TOTAL_SIZE = 36;

    /**
     * Inventário pessoal do jogador (estilo Minecraft: 27 slots principais + grelha
     * 2x2 de crafting, o resultado e 4 slots de armadura).
     */
    private final Container personalInventory = new Container(INVENTORY_TITLE, PERSONAL_INV_TOTAL_SIZE);

    public Player() {
        super("Player", 100);
        // Enquanto não existe crafting, o jogador começa com estes blocos
        hotbar.addItem(new ChestItem(4));
        hotbar.addItem(new CraftingTableItem(4));
        hotbar.addItem(new FurnaceItem(4));
        hotbar.addItem(new FamilyItem<>(WoodType.OAK, WoodPart.LOG, 64));
        hotbar.addItem(new SandItem(64));
        hotbar.addItem(new DiamondItem(64));

        // ===== TESTE: blocos novos (apagar quando o TerrainGenerator gerar
        // árvores/minérios) =====
        hotbar.addItem(new GravelItem(64));
        hotbar.addItem(new FamilyItem<>(WoodType.OAK, WoodPart.LOG, 64));
        hotbar.addItem(new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS, 64));
        hotbar.addItem(new FamilyItem<>(WoodType.OAK, WoodPart.LEAVES, 64));
        personalInventory.addItem(new IronIngotItem(64));
        // personalInventory.addItem(OreType.IRON, OrePart, 64);
        // hotbar.addItem(new CactusItem(64));

        // personalInventory.addItem(new CactusItem(64));
        // Tronco, tábuas e folhas de todas as madeiras exceto carvalho (que já está na
        // hotbar)
        for (WoodType w : WoodType.values()) {
            if (w == WoodType.OAK)
                continue;
            for (WoodPart p : WoodPart.values()) {
                personalInventory.addItem(new FamilyItem<>(w, p, 64));
            }
        }
        for (OreType o : OreType.values()) {
            if (o == OreType.IRON)
                continue;
            for (OrePart p : OrePart.values()) {
                personalInventory.addItem(new FamilyItem<>(o, p, 64));
            }
        }
        // Pedras naturais exceto a normal (que se obtém a partir do terreno)
        // for (StoneType s : StoneType.values()) {
        //     if (s == StoneType.STONE)
        //         continue;
        //     personalInventory.addItem(new FamilyItem<>(s, StonePart.RAW, 64));
        // }
        // Relvas de todos os biomas (ao partir dão terra, por isso só se obtêm aqui)
        // for (GrassType g : GrassType.values()) {
        //     personalInventory.addItem(new FamilyItem<>(g, GrassPart.BLOCK, 64));
        // }
        // personalInventory.addItem(new SnowItem(64));
        // personalInventory.addItem(new IceItem(64));
        // ===== FIM TESTE =====
    }

    /**
     * Retorna a hotbar (barra de acesso rápido de 9 slots) do jogador.
     */
    public Container getHotbar() {
        return hotbar;
    }

    /**
     * Retorna o índice do slot atualmente selecionado na hotbar (0 a 8).
     */
    public int getSelectedSlot() {
        return selectedSlot;
    }

    /**
     * Define o slot selecionado na hotbar, garantindo que o índice permanece dentro
     * dos limites válidos (0 a 8).
     *
     * @param slot Novo índice do slot.
     */
    public void setSelectedSlot(int slot) {
        int size = hotbar.getSize();
        if (size <= 0)
            return;
        this.selectedSlot = ((slot % size) + size) % size;
    }

    /**
     * Retorna o item atualmente selecionado na hotbar, ou null se o slot estiver
     * vazio.
     */
    public Item getSelectedItem() {
        return hotbar.getItem(selectedSlot);
    }

    /**
     * Recolhe um item e guarda-o no inventário do jogador.
     * Tal como no Minecraft, tenta inserir primeiro na hotbar; se esta estiver
     * cheia,
     * tenta armazenar no inventário pessoal.
     *
     * @param item Item a recolher.
     * @return true se o item foi guardado com sucesso; false se ambos os
     *         inventários estiverem cheios.
     */
    public boolean collectItem(Item item) {
        if (item == null)
            return false;
        if (hotbar.addItem(item)) {
            return true;
        }
        return personalInventory.addItem(item, INV_SIZE);
    }

    /**
     * Calcula a redução total de dano somando todas as peças de armadura equipadas.
     */
    public float getTotalArmorDefense() {
        float total = 0f;
        for (int i = ARMOR_SLOT_START; i <= BOOTS_SLOT; i++) {
            if (personalInventory.getItem(i) instanceof ArmorItem armor) {
                total += armor.getDamageReduction();
            }
        }
        return total;
    }

    /**
     * Gasta durabilidade em todas as peças de armadura equipadas.
     * Remove automaticamente qualquer peça cuja durabilidade chegue a 0.
     */
    private void damageEquippedArmor(int amount) {
        if (amount <= 0)
            return;
        for (int i = ARMOR_SLOT_START; i <= BOOTS_SLOT; i++) {
            if (personalInventory.getItem(i) instanceof ArmorItem armor) {
                if (armor.consumeDurability(amount)) {
                    personalInventory.setItem(i, null);
                    System.out.println("[Player] A tua peça de armadura partiu: " + armor.getName());
                }
            }
        }
    }

    /**
     * Retorna o inventário pessoal (próprio) do jogador.
     */
    public Container getPersonalInventory() {
        return personalInventory;
    }

    /**
     * Abre diretamente o inventário do jogador.
     */
    public void openPersonalInventory() {
        openContainer(personalInventory);
    }

    /**
     * Define o contentor ativo para o jogador, sinalizando à interface gráfica para
     * abrir a janela.
     * 
     * @param container Contentor aberto.
     */
    public void openContainer(Container container) {
        this.openContainer = container;
    }

    /**
     * Fecha o contentor atualmente aberto pelo jogador.
     */
    public void closeContainer() {
        this.openContainer = null;
    }

    /**
     * Retorna o contentor que o jogador tem aberto de momento.
     * 
     * @return O Container atual ou null se nenhum estiver aberto.
     */
    public Container getOpenContainer() {
        return openContainer;
    }

    /**
     * Verifica se o jogador tem algum contentor aberto.
     * 
     * @return true se tiver um contentor aberto, false em caso contrário.
     */
    public boolean hasOpenContainer() {
        return openContainer != null;
    }

    /** Percentagem máxima de dano que a armadura pode absorver. */
    private static final float MAX_ARMOR_REDUCTION = 0.8f;
    /** Defesa total que corresponde à redução máxima (ex.: conjunto completo de diamante). */
    private static final float FULL_ARMOR_DEFENSE = 40f;

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0)
            return;
        float defense = getTotalArmorDefense();
        float reduction = Math.min(MAX_ARMOR_REDUCTION, defense / FULL_ARMOR_DEFENSE * MAX_ARMOR_REDUCTION);
        int reducedDamage = Math.max(1, Math.round(amount * (1f - reduction)));
        damageEquippedArmor(1);
        super.takeDamage(reducedDamage);
        System.out.println("[Player] Dano recebido: -" + reducedDamage + " (bruto: " + amount + ", defesa: " + defense
                + ", redução: " + Math.round(reduction * 100) + "%) | Vida: " + getHealth() + "/" + getMaxHealth());
    }

    @Override
    protected void onDeath() {
        System.out.println("[Player] Morreste!");
    }

    // Resetar a vida do player
    public void resetHealth() {
        setHealth(getMaxHealth());
    }
}