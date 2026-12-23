package jogo.appstate;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import com.jme3.util.BufferUtils;

import jogo.gameobject.character.Player;
import jogo.gameobject.item.ArmorItem;
import jogo.gameobject.item.ArmorType;
import jogo.gameobject.item.CraftingManager;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SmeltingManager;
import jogo.gameobject.item.ToolItem;
import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.inventory.FurnaceContainer;
import jogo.voxel.VoxelBlockType;
import jogo.voxel.VoxelWorld;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.FurnaceBlockType;
import jogo.voxel.blocks.LiquidBlockType;

/**
 * AppState da interface visual (HUD).
 * Observa de forma reativa o estado do Player:
 * - Renderiza a hotbar estilo Minecraft no fundo do ecrã com texturas e
 * quantidades (stacks).
 * - Quando o jogador abre um contentor, renderiza a janela gráfica com título e
 * slots,
 * liberta o cursor do rato e permite pegar/mover/empilhar itens entre o
 * inventário e a hotbar.
 */
public class HudAppState extends BaseAppState {

    /** Representa a área clicável de um slot na interface 2D. */
    private record SlotHitbox(Container container, int slotIndex, float x, float y, float size) {
        boolean contains(float px, float py) {
            return px >= x && px <= x + size && py >= y && py <= y + size;
        }
    }

    /**
     * Medidas calculadas da janela de um contentor (painel, grelha de slots e
     * inventário do jogador por baixo) e o material dos slots, partilhados pelos
     * métodos que a desenham.
     */
    private record ContainerLayout(float panelX, float panelY, float panelW, float panelH,
            float startGridX, float startGridY, float gridH, int cols, int displaySize,
            boolean showPlayerInv, float invGridW, Material slotMat) {
    }

    private static final String UNSHADED = "Common/MatDefs/Misc/Unshaded.j3md";
    private static final ColorRGBA SLOT_COLOR = new ColorRGBA(0.24f, 0.24f, 0.28f, 0.90f);

    // Medidas da janela dos contentores
    private static final float SLOT_SIZE = 44f;
    private static final float SLOT_PADDING = 8f;
    private static final float PANEL_PADDING = 24f;
    private static final float HEADER_H = 46f; // do topo do painel até à primeira linha de slots
    private static final float RESULT_GAP = 28f; // espaço até ao resultado da mesa de crafting
    private static final float FLAME_AREA_H = 28f; // fornalha: espaço da chama entre entrada e combustível
    private static final float ARROW_GAP = 68f; // fornalha: espaço da seta até ao resultado
    private static final int INV_COLS = 9;
    private static final float INV_GAP = 18f; // espaço entre o contentor e o inventário por baixo

    // Medidas da hotbar (os corações também se alinham por elas)
    private static final float HOTBAR_SLOT_SIZE = 44f;
    private static final float HOTBAR_SLOT_PADDING = 6f;
    private static final float HOTBAR_PANEL_PADDING = 8f;
    private static final float HOTBAR_Y = 14f;

    private final Node guiNode;
    private final AssetManager assetManager;
    private final InputAppState input;
    private final Player player;

    private BitmapFont font;
    private BitmapText crosshair;
    private Geometry liquidOverlay; // filtro de ecrã dentro de água/lava
    private int lastCamW = -1, lastCamH = -1; // última resolução usada para centrar a mira
    // Informação no topo do ecrã: zombies mortos e coordenadas (esquerda), dia (direita)
    private static final float INFO_MARGIN = 10f;
    private BitmapText killsText;
    private BitmapText coordsText;
    private BitmapText dayText;
    private Container lastRenderedContainer = null;
    private Node containerNode;

    // Indicadores da janela da fornalha (o estado está no FurnaceContainer)
    private static final String FURNACE_ICON = "Textures/Items/furnace.png";
    private static final String FURNACE_LIT_ICON = "Textures/Items/furnace_lit.png";
    private int lastFurnaceRevision = -1;
    private Geometry furnaceFlameFill;
    private Geometry furnaceArrowFill;
    private Geometry furnaceStateIcon;
    // Barra de vida (corações estilo Minecraft)
    private static final int HEART_COUNT = 10;
    private static final float HEART_SIZE = 18f;
    private static final float HEART_SPACING = 2f;
    // Máscara 9x9: '#' contorno, 'o' interior, 'h' brilho, '.' transparente
    private static final String[] HEART_MASK = {
            ".##...##.",
            "#hh#.#oo#",
            "#hoo#ooo#",
            "#ooooooo#",
            ".#ooooo#.",
            "..#ooo#..",
            "...#o#...",
            "....#....",
            "........."
    };

    private Node healthNode;
    private Material heartFullMat, heartHalfMat, heartEmptyMat;
    private int lastHealth = -1;
    private int lastMaxHealth = -1;
    private int lastHealthScreenW = -1;
    private int lastHealthScreenH = -1;

    // Estado reativo da Hotbar (estilo Minecraft)
    private Node hotbarNode;
    private int lastSelectedSlot = -1;
    private final Item[] lastHotbarItems = new Item[Player.HOTBAR_SIZE];
    private final int[] lastHotbarQuantities = new int[Player.HOTBAR_SIZE];
    private final int[] lastHotbarDurability = new int[Player.HOTBAR_SIZE];

    private static int durabilityOf(Item item) {
        if (item instanceof ToolItem t)
            return t.getDurability();
        if (item instanceof ArmorItem a)
            return a.getDurability();
        return -1;
    }
    private int lastScreenW = -1;
    private int lastScreenH = -1;

    // Hitboxes dos slots ativos (separados por contentor aberto e hotbar)
    private final List<SlotHitbox> containerHitboxes = new ArrayList<>();
    private final List<SlotHitbox> hotbarHitboxes = new ArrayList<>();

    // Item atualmente "agarrado" pelo cursor do rato no inventário
    private Item heldItem = null;
    private Node heldItemNode = null;

    // Cache de materiais de textura para ícones de itens
    private final Map<String, Material> itemIconMaterials = new HashMap<>();
    private final Map<ColorRGBA, Material> colorMaterials = new HashMap<>();
    private static final ColorRGBA DURABILITY_BG = new ColorRGBA(0.05f, 0.05f, 0.05f, 0.9f);

    public HudAppState(Node guiNode, AssetManager assetManager, InputAppState input, Player player) {
        this.guiNode = guiNode;
        this.assetManager = assetManager;
        this.input = input;
        this.player = player;
    }

    public HudAppState(Node guiNode, AssetManager assetManager) {
        this(guiNode, assetManager, null, null);
    }

    @Override
    protected void initialize(Application app) {
        font = assetManager.loadFont("Interface/Fonts/Default.fnt");
        crosshair = new BitmapText(font);
        crosshair.setText("+");
        crosshair.setSize(font.getCharSet().getRenderedSize() * 2f);
        guiNode.attachChild(crosshair);
        centerCrosshair();
        System.out.println("HudAppState initialized: crosshair attached");
        heartFullMat = createHeartMaterial(HEART_MASK[0].length()); // tudo vermelho
        heartHalfMat = createHeartMaterial(HEART_MASK[0].length() / 2 + 1); // metade esquerda
        heartEmptyMat = createHeartMaterial(0); // vazio
        createLiquidOverlay();

        killsText = createInfoText();
        coordsText = createInfoText();
        dayText = createInfoText();
    }

    private BitmapText createInfoText() {
        BitmapText text = new BitmapText(font);
        text.setSize(font.getCharSet().getRenderedSize() * 1.1f);
        text.setColor(ColorRGBA.White);
        guiNode.attachChild(text);
        return text;
    }

    /**
     * Atualiza os textos do topo do ecrã: zombies mortos (atual + recorde) e
     * coordenadas no canto superior esquerdo, e o dia no canto superior direito.
     */
    private void updateInfoTexts() {
        Camera c = getApplication().getCamera();
        float screenW = c.getWidth();
        float screenH = c.getHeight();

        NpcAppState npcs = getState(NpcAppState.class);
        int kills = npcs != null ? npcs.getScores().getCurrentKills() : 0;
        int best = npcs != null ? npcs.getScores().getBest() : 0;
        setTextIfChanged(killsText, "Zombies mortos: " + kills + "  (Recorde: " + best + ")");

        var pos = player.getPosition();
        setTextIfChanged(coordsText, "XYZ: " + (int) Math.floor(pos.x) + " / " + (int) Math.floor(pos.y)
                + " / " + (int) Math.floor(pos.z));

        DayNightAppState dayNight = getState(DayNightAppState.class);
        if (dayNight != null) {
            setTextIfChanged(dayText, "Dia " + dayNight.getDay() + (dayNight.isNight() ? " (Noite)" : ""));
        }

        float top = screenH - INFO_MARGIN;
        killsText.setLocalTranslation(INFO_MARGIN, top, 5);
        coordsText.setLocalTranslation(INFO_MARGIN, top - killsText.getLineHeight(), 5);
        dayText.setLocalTranslation(screenW - dayText.getLineWidth() - INFO_MARGIN, top, 5);
    }

    private static void setTextIfChanged(BitmapText text, String value) {
        if (!value.equals(text.getText())) {
            text.setText(value);
        }
    }

    /** Cria o filtro de ecrã dos líquidos (escondido), por trás de todo o HUD. */
    private void createLiquidOverlay() {
        Material mat = new Material(assetManager, UNSHADED);
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        liquidOverlay = new Geometry("LiquidOverlay", new Quad(1f, 1f));
        liquidOverlay.setMaterial(mat);
        liquidOverlay.setLocalTranslation(0, 0, -1);
        liquidOverlay.setCullHint(Spatial.CullHint.Always);
        guiNode.attachChild(liquidOverlay);
    }

    /** Mostra o filtro com a cor do líquido onde a câmara está, ou esconde-o fora de líquidos. */
    private void updateLiquidOverlay(Camera cam) {
        WorldAppState world = getState(WorldAppState.class);
        VoxelWorld voxelWorld = world != null ? world.getVoxelWorld() : null;
        if (voxelWorld != null) {
            Vector3f eyes = cam.getLocation();
            VoxelBlockType block = voxelWorld.getBlockType((int) Math.floor(eyes.x),
                    (int) Math.floor(eyes.y), (int) Math.floor(eyes.z));
            if (block instanceof LiquidBlockType liquid) {
                liquidOverlay.getMaterial().setColor("Color", liquid.getScreenTint());
                liquidOverlay.setLocalScale(cam.getWidth(), cam.getHeight(), 1f);
                liquidOverlay.setCullHint(Spatial.CullHint.Inherit);
                return;
            }
        }
        liquidOverlay.setCullHint(Spatial.CullHint.Always);
    }

    private void centerCrosshair() {
        if (getApplication() == null)
            return;
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int w = sapp.getCamera().getWidth();
        int h = sapp.getCamera().getHeight();
        float x = (w - crosshair.getLineWidth()) / 2f;
        float y = (h + crosshair.getLineHeight()) / 2f;
        crosshair.setLocalTranslation(x, y, 0);
    }

    @Override
    public void update(float tpf) {
        Camera c = getApplication().getCamera();
        recenterCrosshairIfResized(c);
        updateLiquidOverlay(c);
        if (player == null)
            return;

        Container current = player.getOpenContainer();
        if (current != lastRenderedContainer && !onOpenContainerChanged(current)) {
            return; // o contentor teve de ficar aberto: o item agarrado não coube em lado nenhum
        }
        processUiClicks(current);
        updateFurnaceUI(current); // atualiza os indicadores quando a fornalha está aberta
        updateHeldItemPosition(); // o ícone do item agarrado segue o cursor
        updateHotbarIfNeeded();
        updateHealthBarIfNeeded();
        updateInfoTexts();
    }

    /** Só recentra a mira quando a resolução da janela muda. */
    private void recenterCrosshairIfResized(Camera c) {
        if (c.getWidth() != lastCamW || c.getHeight() != lastCamH) {
            lastCamW = c.getWidth();
            lastCamH = c.getHeight();
            centerCrosshair();
        }
    }

    /**
     * O jogador abriu ou fechou um contentor: desenha ou esconde a janela e liberta
     * ou prende o rato.
     * @return false se o contentor teve de ficar aberto (o item agarrado não coube em lado nenhum)
     */
    private boolean onOpenContainerChanged(Container current) {
        Container previous = lastRenderedContainer;
        if (current == null && heldItem != null && !returnHeldItem(previous)) {
            // Sem espaço no inventário nem no contentor: mantém o contentor aberto com o item na mão
            player.openContainer(previous);
            refreshContainerViews(previous);
            return false;
        }

        lastRenderedContainer = current;
        if (current != null) {
            showContainerUI(current);
        } else {
            hideContainerUI();
        }
        setUiMode(current != null);
        return true;
    }

    /**
     * Ao fechar um contentor com um item na mão, devolve-o ao inventário ou, se não
     * couber, ao próprio contentor.
     * @return true se o item foi todo guardado
     */
    private boolean returnHeldItem(Container previous) {
        boolean collectedAll = player.collectItem(heldItem);
        if (!collectedAll && previous != null && previous != player.getPersonalInventory()) {
            // Na mesa e na fornalha, não deixa devolver o item agarrado para o slot de resultado
            collectedAll = switch (previous.getKind()) {
                case CRAFTING_TABLE -> previous.addItem(heldItem, CraftingTableBlockType.RESULT_SLOT);
                case FURNACE -> previous.addItem(heldItem, FurnaceBlockType.RESULT_SLOT);
                default -> previous.addItem(heldItem);
            };
        }
        if (collectedAll) {
            heldItem = null;
            hideHeldItemUI();
        }
        return collectedAll;
    }

    /**
     * Com uma janela aberta liberta e mostra o cursor (e deita fora cliques antigos);
     * com a janela fechada volta a prender o rato.
     */
    private void setUiMode(boolean windowOpen) {
        if (input != null) {
            input.setMouseCaptured(!windowOpen);
            if (windowOpen) {
                input.consumeUiLeftClickRequested();
                input.consumeUiRightClickRequested();
            }
        }
        if (getApplication() != null) {
            getApplication().getInputManager().setCursorVisible(windowOpen);
        }
    }

    /** Processa os cliques do rato com uma janela aberta; sem janela, deita fora cliques residuais. */
    private void processUiClicks(Container current) {
        if (input == null)
            return;
        if (current != null && !input.isMouseCaptured()) {
            boolean leftClick = input.consumeUiLeftClickRequested();
            boolean rightClick = input.consumeUiRightClickRequested();
            if (leftClick || rightClick) {
                handleInventoryClick(current, leftClick);
            }
        } else {
            input.consumeUiLeftClickRequested();
            input.consumeUiRightClickRequested();
        }
    }

    /**
     * Mostra o estado da fornalha aberta. Quem a faz trabalhar é o VoxelWorld;
     * aqui só se redesenha a janela quando os itens mudam.
     */
    private void updateFurnaceUI(Container openContainer) {
        if (!(openContainer instanceof FurnaceContainer furnace)) return;
        if (furnace.getRevision() != lastFurnaceRevision) {
            showContainerUI(furnace);
        } else {
            updateFurnaceIndicators(furnace);
        }
    }

    /** Atualiza a chama, a seta e o ícone aceso/apagado. */
    private void updateFurnaceIndicators(FurnaceContainer furnace) {
        if (furnaceFlameFill != null) {
            furnaceFlameFill.setLocalScale(1f, Math.max(0.01f, Math.min(1f, furnace.getBurnRatio())), 1f);
        }
        if (furnaceArrowFill != null) {
            furnaceArrowFill.setLocalScale(Math.max(0.01f, Math.min(1f, furnace.getSmeltRatio())), 1f, 1f);
        }
        if (furnaceStateIcon != null) {
            Material icon = getItemIconMaterial(furnace.isLit() ? FURNACE_LIT_ICON : FURNACE_ICON);
            if (icon != null) furnaceStateIcon.setMaterial(icon);
        }
    }

    /**
     * Clique no slot de resultado de uma grelha de crafting (mesa ou inventário pessoal):
     * fabrica o item para a mão, ou junta-o ao que já está na mão se for do mesmo tipo e couber.
     * @param craft     consome os ingredientes e devolve o item fabricado
     * @param findMatch calcula o próximo resultado com o que sobrou na grelha
     */
    private void handleCraftingResultClick(Container grid, Item slotItem, int resultSlot,
            Function<Container, Item> craft, Function<Container, Item> findMatch) {
        if (slotItem == null) return;
        if (heldItem == null) {
            heldItem = craft.apply(grid);
        } else if (heldItem.canStackWith(slotItem)
                && heldItem.getQuantity() + slotItem.getQuantity() <= heldItem.getMaxStackSize()) {
            Item crafted = craft.apply(grid);
            if (crafted != null) {
                heldItem.addQuantity(crafted.getQuantity());
            }
        }
        // Recalcula o próximo resultado caso ainda sobrem ingredientes na grelha
        grid.setItem(resultSlot, findMatch.apply(grid));
        refreshContainerViews(grid);
    }

    /**
     * Trata cliques com o botão esquerdo/direito sobre os slots do contentor aberto
     * ou da hotbar, permitindo pegar, largar, dividir e empilhar itens ao estilo
     * Minecraft.
     */
    private void handleInventoryClick(Container openContainer, boolean isLeftClick) {
        if (getApplication() == null)
            return;
        Vector2f cursor = getApplication().getInputManager().getCursorPosition();
        SlotHitbox hit = findHitboxAt(cursor.x, cursor.y);
        if (hit == null)
            return;

        Container target = hit.container();
        int slotIdx = hit.slotIndex();
        if (target == openContainer && handleSpecialSlot(openContainer, slotIdx)) {
            return;
        }

        if (isLeftClick) {
            handleLeftClick(target, slotIdx);
        } else {
            handleRightClick(target, slotIdx);
        }
        updateCraftingResult(openContainer);
        refreshContainerViews(openContainer);
    }

    /**
     * Slots do contentor aberto com regras próprias: os resultados de crafting e da
     * fornalha (só se tiram, não se põem itens lá), a armadura (só a peça certa) e o
     * combustível (só combustíveis).
     * @return true se o clique já foi tratado ou foi recusado
     */
    private boolean handleSpecialSlot(Container open, int slotIdx) {
        Item slotItem = open.getItem(slotIdx);
        switch (open.getKind()) {
            case CRAFTING_TABLE -> {
                if (slotIdx == CraftingTableBlockType.RESULT_SLOT) {
                    handleCraftingResultClick(open, slotItem, slotIdx,
                            CraftingManager::craft, CraftingManager::findMatch);
                    return true;
                }
            }
            case INVENTORY -> {
                if (slotIdx == Player.CRAFT_RESULT_SLOT) {
                    handleCraftingResultClick(open, slotItem, slotIdx,
                            CraftingManager::craftFromInventory, CraftingManager::findInventoryMatch);
                    return true;
                }
                return isArmorSlotRejected(slotIdx);
            }
            case FURNACE -> {
                if (slotIdx == FurnaceBlockType.RESULT_SLOT) {
                    handleFurnaceResultClick(open, slotItem);
                    return true;
                }
                return slotIdx == FurnaceBlockType.FUEL_SLOT && heldItem != null
                        && !SmeltingManager.isFuel(heldItem);
            }
            default -> {
            }
        }
        return false;
    }

    /** Nos slots de armadura (32 a 35) só se pode pousar a peça correspondente. */
    private boolean isArmorSlotRejected(int slotIdx) {
        boolean isArmorSlot = slotIdx >= Player.ARMOR_SLOT_START && slotIdx <= Player.BOOTS_SLOT;
        return isArmorSlot && heldItem != null
                && !(heldItem instanceof ArmorItem armor && isMatchingArmorSlot(armor, slotIdx));
    }

    /** Tira o resultado da fornalha para a mão, ou junta-o ao que já está na mão até ao limite da pilha. */
    private void handleFurnaceResultClick(Container furnace, Item slotItem) {
        if (slotItem == null) return;
        if (heldItem == null) {
            heldItem = slotItem;
            furnace.setItem(FurnaceBlockType.RESULT_SLOT, null);
        } else if (heldItem.canStackWith(slotItem)) {
            int space = heldItem.getMaxStackSize() - heldItem.getQuantity();
            int toMove = Math.min(space, slotItem.getQuantity());
            if (toMove > 0) {
                heldItem.addQuantity(toMove);
                slotItem.addQuantity(-toMove);
                if (slotItem.getQuantity() <= 0) {
                    furnace.setItem(FurnaceBlockType.RESULT_SLOT, null);
                }
            }
        }
        refreshContainerViews(furnace);
    }

    /** Botão esquerdo: pega na pilha, pousa-a, junta-a à do slot ou troca as duas. */
    private void handleLeftClick(Container target, int slotIdx) {
        Item slotItem = target.getItem(slotIdx);
        if (heldItem == null) {
            if (slotItem != null) { // Pegar na pilha inteira do slot
                heldItem = slotItem;
                target.setItem(slotIdx, null);
            }
        } else if (slotItem == null) { // Colocar a pilha agarrada no slot vazio
            target.setItem(slotIdx, heldItem);
            heldItem = null;
        } else if (canStackHeldInto(slotItem)) { // Empilhar no slot existente até ao limite máximo
            int space = slotItem.getMaxStackSize() - slotItem.getQuantity();
            int toMove = Math.min(space, heldItem.getQuantity());
            slotItem.addQuantity(toMove);
            decrementHeld(toMove);
        } else { // Trocar o item agarrado com o item do slot
            target.setItem(slotIdx, heldItem);
            heldItem = slotItem;
        }
    }

    /** Botão direito: com a mão vazia tira metade da pilha; com um item na mão pousa 1 unidade. */
    private void handleRightClick(Container target, int slotIdx) {
        Item slotItem = target.getItem(slotIdx);
        if (heldItem == null) {
            if (slotItem != null) {
                takeHalf(target, slotIdx, slotItem);
            }
        } else if (slotItem == null) {
            target.setItem(slotIdx, heldItem.copyWithQuantity(1));
            decrementHeld(1);
        } else if (canStackHeldInto(slotItem)) {
            slotItem.addQuantity(1);
            decrementHeld(1);
        }
    }

    /** Põe na mão metade da pilha do slot (arredondada para cima). */
    private void takeHalf(Container target, int slotIdx, Item slotItem) {
        int total = slotItem.getQuantity();
        int take = (total + 1) / 2;
        int remain = total - take;
        heldItem = slotItem.copyWithQuantity(take);
        if (remain > 0) {
            slotItem.setQuantity(remain);
        } else {
            target.setItem(slotIdx, null);
        }
    }

    /** O item na mão pode juntar-se à pilha do slot, e esta ainda não está cheia? */
    private boolean canStackHeldInto(Item slotItem) {
        return slotItem.canStackWith(heldItem) && slotItem.getQuantity() < slotItem.getMaxStackSize();
    }

    /** Tira unidades do item na mão; a mão fica vazia quando chega a 0. */
    private void decrementHeld(int amount) {
        heldItem.addQuantity(-amount);
        if (heldItem.getQuantity() <= 0) {
            heldItem = null;
        }
    }

    /** Recalcula o resultado da grelha de crafting (mesa ou inventário) depois de mexer nos ingredientes. */
    private void updateCraftingResult(Container open) {
        switch (open.getKind()) {
            case CRAFTING_TABLE -> open.setItem(CraftingTableBlockType.RESULT_SLOT, CraftingManager.findMatch(open));
            case INVENTORY -> open.setItem(Player.CRAFT_RESULT_SLOT, CraftingManager.findInventoryMatch(open));
            default -> {
            }
        }
    }

    /** Redesenha a janela, a hotbar e o item agarrado, para mostrar logo a alteração. */
    private void refreshContainerViews(Container open) {
        showContainerUI(open);
        forceRebuildHotbar();
        rebuildHeldItemUI();
    }

    private boolean isMatchingArmorSlot(ArmorItem armor, int slotIdx) {
        return switch (slotIdx) {
            case Player.HELMET_SLOT -> armor.getType() == ArmorType.HELMET;
            case Player.CHESTPLATE_SLOT -> armor.getType() == ArmorType.CHESTPLATE;
            case Player.LEGGINGS_SLOT -> armor.getType() == ArmorType.LEGGINGS;
            case Player.BOOTS_SLOT -> armor.getType() == ArmorType.BOOTS;
            default -> false;
        };
    }

    private SlotHitbox findHitboxAt(float px, float py) {
        for (SlotHitbox box : containerHitboxes) {
            if (box.contains(px, py))
                return box;
        }
        for (SlotHitbox box : hotbarHitboxes) {
            if (box.contains(px, py))
                return box;
        }
        return null;
    }

    /**
     * Constrói dinamicamente a geometria 2D da interface gráfica do contentor:
     * painel de fundo, título, slots do contentor, inventário do jogador e rodapé.
     */
    private void showContainerUI(Container container) {
        hideContainerUI();
        if (getApplication() == null)
            return;

        containerNode = new Node("ContainerUI");
        containerHitboxes.clear();

        ContainerLayout layout = computeContainerLayout(container);
        drawContainerBackground(container, layout);
        if (container.getKind() == ContainerKind.FURNACE) {
            drawFurnace(container, layout);
        } else {
            drawGridSlots(container, layout);
        }
        if (container.getKind() == ContainerKind.INVENTORY) {
            drawArmorSlots(container, layout);
            drawInventoryCraftGrid(container, layout);
        } else if (layout.showPlayerInv()) {
            drawPlayerInventoryBelow(layout);
        }
        drawContainerFooter(layout);

        guiNode.attachChild(containerNode);
    }

    /** Calcula o tamanho e a posição do painel e da grelha de slots para o tipo de contentor. */
    private ContainerLayout computeContainerLayout(Container container) {
        Camera cam = getApplication().getCamera();
        ContainerKind kind = container.getKind();
        boolean isCraftingTable = kind == ContainerKind.CRAFTING_TABLE;
        boolean isPersonalInventory = kind == ContainerKind.INVENTORY;
        int displaySize = isPersonalInventory ? Player.INV_SIZE : container.getSize();
        float craftAreaH = isPersonalInventory ? (2 * SLOT_SIZE + SLOT_PADDING + 16f) : 0f;

        // Disposição em grelha: 3x3 + resultado (Mesa), vertical com chama/seta (Fornalha), ou até 9 colunas
        int cols = isCraftingTable ? 3 : (displaySize <= 9 ? displaySize : 9);
        int rows = isCraftingTable ? 3 : (int) Math.ceil((double) displaySize / cols);
        float gridW = kind == ContainerKind.FURNACE ? SLOT_SIZE + ARROW_GAP + SLOT_SIZE
                : cols * SLOT_SIZE + (cols - 1) * SLOT_PADDING + (isCraftingTable ? RESULT_GAP + SLOT_SIZE : 0f);
        float gridH = kind == ContainerKind.FURNACE ? SLOT_SIZE + FLAME_AREA_H + SLOT_SIZE
                : rows * SLOT_SIZE + (rows - 1) * SLOT_PADDING;

        // Espaço extra por baixo para o inventário pessoal (27 slots: 3x9) quando se abre um contentor externo
        boolean showPlayerInv = !isPersonalInventory && player != null && player.getPersonalInventory() != null;
        int invRows = showPlayerInv ? (int) Math.ceil((double) Player.INV_SIZE / INV_COLS) : 0;
        float invGridW = showPlayerInv ? (INV_COLS * SLOT_SIZE + (INV_COLS - 1) * SLOT_PADDING) : 0f;
        float invAreaH = showPlayerInv ? (INV_GAP + invRows * SLOT_SIZE + (invRows - 1) * SLOT_PADDING) : 0f;

        float panelW = Math.max(Math.max(gridW, invGridW) + PANEL_PADDING * 2, 320f);
        float panelH = gridH + craftAreaH + invAreaH + PANEL_PADDING * 2 + 76f; // Espaço para cabeçalho e rodapé
        float panelX = (cam.getWidth() - panelW) / 2f;
        float panelY = (cam.getHeight() - panelH) / 2f + 24f; // Ligeiramente acima da hotbar

        float startGridX = panelX + (panelW - gridW) / 2f;
        float startGridY = panelY + panelH - HEADER_H - craftAreaH - SLOT_SIZE;
        return new ContainerLayout(panelX, panelY, panelW, panelH, startGridX, startGridY, gridH, cols,
                displaySize, showPlayerInv, invGridW, unshadedMaterial(SLOT_COLOR));
    }

    /** Painel de fundo e título do contentor. */
    private void drawContainerBackground(Container container, ContainerLayout l) {
        attachQuad(containerNode, "ContainerBG", l.panelW(), l.panelH(),
                unshadedMaterial(new ColorRGBA(0.12f, 0.12f, 0.16f, 0.94f)), l.panelX(), l.panelY(), 0);

        BitmapText titleText = createText(container.getTitle() + " (" + container.getSize() + " slots)",
                1.25f, ColorRGBA.White);
        titleText.setLocalTranslation(l.panelX() + PANEL_PADDING, l.panelY() + l.panelH() - 12f, 1);
        containerNode.attachChild(titleText);
    }

    /** Slots em grelha do baú, da mesa de crafting, do inventário pessoal ou de um contentor genérico. */
    private void drawGridSlots(Container container, ContainerLayout l) {
        boolean isCraftingTable = container.getKind() == ContainerKind.CRAFTING_TABLE;
        for (int i = 0; i < l.displaySize(); i++) {
            float sx;
            float sy;
            if (isCraftingTable && i == CraftingTableBlockType.RESULT_SLOT) {
                // Resultado da mesa: à direita da grelha 3x3, na altura da linha do meio
                sx = l.startGridX() + 3 * (SLOT_SIZE + SLOT_PADDING) - SLOT_PADDING + RESULT_GAP;
                sy = l.startGridY() - (SLOT_SIZE + SLOT_PADDING);
            } else {
                sx = l.startGridX() + (i % l.cols()) * (SLOT_SIZE + SLOT_PADDING);
                sy = l.startGridY() - (i / l.cols()) * (SLOT_SIZE + SLOT_PADDING);
            }
            attachContainerSlot("Slot_" + i, container, i, sx, sy, l);
        }
    }

    /**
     * Fornalha: entrada (0) e combustível (1) à esquerda, resultado (2) à direita,
     * com a chama, a seta de progresso e o ícone aceso/apagado.
     */
    private void drawFurnace(Container container, ContainerLayout l) {
        float inputX = l.startGridX();
        float inputY = l.startGridY();
        float fuelY = inputY - SLOT_SIZE - FLAME_AREA_H;
        float resultX = inputX + SLOT_SIZE + ARROW_GAP;
        float resultY = inputY - (SLOT_SIZE + FLAME_AREA_H) / 2f;

        float[][] coords = { { inputX, inputY }, { inputX, fuelY }, { resultX, resultY } };
        for (int i = 0; i < FurnaceBlockType.SIZE; i++) {
            attachContainerSlot("FurnaceSlot_" + i, container, i, coords[i][0], coords[i][1], l);
        }
        drawFurnaceFlame(inputX, fuelY, l.slotMat());
        drawFurnaceArrow(inputX, resultY, l.slotMat());
        drawFurnaceStateIcon(resultX, resultY);

        if (container instanceof FurnaceContainer furnace) {
            lastFurnaceRevision = furnace.getRevision();
            updateFurnaceIndicators(furnace);
        }
    }

    /** Indicador de chama por cima do combustível (fundo + preenchimento laranja animado na vertical). */
    private void drawFurnaceFlame(float fuelX, float fuelY, Material slotMat) {
        float flameW = 16f;
        float flameH = 20f;
        float flameX = fuelX + (SLOT_SIZE - flameW) / 2f;
        float flameY = fuelY + SLOT_SIZE + (FLAME_AREA_H - flameH) / 2f;
        attachQuad(containerNode, "FurnaceFlameBG", flameW, flameH, slotMat, flameX, flameY, 1);
        furnaceFlameFill = attachQuad(containerNode, "FurnaceFlameFill", flameW, flameH,
                unshadedMaterial(ColorRGBA.Orange), flameX, flameY, 2);
    }

    /** Seta de progresso entre a entrada e o resultado (fundo + preenchimento branco animado na horizontal). */
    private void drawFurnaceArrow(float inputX, float resultY, Material slotMat) {
        float arrowW = 44f;
        float arrowH = 12f;
        float arrowX = inputX + SLOT_SIZE + (ARROW_GAP - arrowW) / 2f;
        float arrowY = resultY + (SLOT_SIZE - arrowH) / 2f;
        attachQuad(containerNode, "FurnaceArrowBG", arrowW, arrowH, slotMat, arrowX, arrowY, 1);
        furnaceArrowFill = attachQuad(containerNode, "FurnaceArrowFill", arrowW, arrowH,
                unshadedMaterial(ColorRGBA.White), arrowX, arrowY, 2);
    }

    /** Ícone da fornalha por cima do resultado: aceso ou apagado. */
    private void drawFurnaceStateIcon(float resultX, float resultY) {
        float stateIconSize = 32f;
        Material stateIconMat = getItemIconMaterial(FURNACE_ICON);
        if (stateIconMat != null) {
            furnaceStateIcon = attachQuad(containerNode, "FurnaceStateIcon", stateIconSize, stateIconSize,
                    stateIconMat, resultX + (SLOT_SIZE - stateIconSize) / 2f, resultY + SLOT_SIZE + 4f, 2);
        }
    }

    /** Slots de armadura (32 a 35) em linha no topo esquerdo do inventário, com uma letra quando vazios. */
    private void drawArmorSlots(Container container, ContainerLayout l) {
        float armorStartX = l.panelX() + PANEL_PADDING;
        float armorY = l.panelY() + l.panelH() - HEADER_H - SLOT_SIZE - (SLOT_SIZE + SLOT_PADDING) / 2f;
        String[] armorLabels = { "C", "P", "L", "B" }; // Capacete, Peitoral, Calças (Leggings), Botas

        for (int i = 0; i < armorLabels.length; i++) {
            int slotIdx = Player.ARMOR_SLOT_START + i;
            float sx = armorStartX + i * (SLOT_SIZE + SLOT_PADDING);
            attachContainerSlot("ArmorSlot_" + i, container, slotIdx, sx, armorY, l);
            if (container.getItem(slotIdx) == null) {
                BitmapText label = createText(armorLabels[i], 0.9f, new ColorRGBA(0.6f, 0.6f, 0.65f, 0.6f));
                float lx = sx + (SLOT_SIZE - label.getLineWidth()) / 2f;
                float ly = armorY + (SLOT_SIZE + label.getLineHeight()) / 2f;
                label.setLocalTranslation(lx, ly, 2);
                containerNode.attachChild(label);
            }
        }
    }

    /** Grelha de crafting 2x2 (slots 27 a 30) no topo direito do inventário, com o resultado (31) à direita. */
    private void drawInventoryCraftGrid(Container container, ContainerLayout l) {
        float craftStartX = l.panelX() + l.panelW() - PANEL_PADDING - (3 * SLOT_SIZE + 2 * SLOT_PADDING + 24f);
        float craftStartY = l.panelY() + l.panelH() - HEADER_H - SLOT_SIZE;
        for (int i = 0; i < 4; i++) {
            float sx = craftStartX + (i % 2) * (SLOT_SIZE + SLOT_PADDING);
            float sy = craftStartY - (i / 2) * (SLOT_SIZE + SLOT_PADDING);
            attachContainerSlot("InvCraftSlot_" + i, container, Player.CRAFT_GRID_START + i, sx, sy, l);
        }

        float resX = craftStartX + 2 * (SLOT_SIZE + SLOT_PADDING) + 20f;
        float resY = craftStartY - (SLOT_SIZE + SLOT_PADDING) / 2f;
        attachContainerSlot("InvCraftResult", container, Player.CRAFT_RESULT_SLOT, resX, resY, l);
    }

    /** Os 27 slots do inventário pessoal por baixo de um contentor externo (baú, mesa ou fornalha). */
    private void drawPlayerInventoryBelow(ContainerLayout l) {
        Container personalInv = player.getPersonalInventory();
        float invStartX = l.panelX() + (l.panelW() - l.invGridW()) / 2f;
        float invStartY = l.startGridY() - l.gridH() - INV_GAP;
        for (int i = 0; i < Player.INV_SIZE; i++) {
            float sx = invStartX + (i % INV_COLS) * (SLOT_SIZE + SLOT_PADDING);
            float sy = invStartY - (i / INV_COLS) * (SLOT_SIZE + SLOT_PADDING);
            attachContainerSlot("PlayerInvSlot_" + i, personalInv, i, sx, sy, l);
        }
    }

    /** Rodapé com as instruções do rato. */
    private void drawContainerFooter(ContainerLayout l) {
        BitmapText footerText = createText("Clique esq: mover/juntar | Clique dir: dividir/1 | [E] Fechar",
                0.85f, new ColorRGBA(0.8f, 0.8f, 0.8f, 1f));
        float footX = l.panelX() + (l.panelW() - footerText.getLineWidth()) / 2f;
        footerText.setLocalTranslation(footX, l.panelY() + 20f, 1);
        containerNode.attachChild(footerText);
    }

    /** Um slot da janela do contentor (fundo, item e área clicável). */
    private void attachContainerSlot(String name, Container container, int slotIdx, float x, float y,
            ContainerLayout l) {
        attachSlot(containerNode, containerHitboxes, name, container, slotIdx, x, y, SLOT_SIZE, l.slotMat(), 1);
    }

    /**
     * Desenha um slot: o quadrado de fundo, o item (se houver) e regista a área
     * clicável. O item fica uma camada (z) acima do fundo.
     */
    private void attachSlot(Node parent, List<SlotHitbox> hitboxes, String name, Container container,
            int slotIdx, float x, float y, float size, Material slotMat, int z) {
        attachQuad(parent, name, size, size, slotMat, x, y, z);
        hitboxes.add(new SlotHitbox(container, slotIdx, x, y, size));
        Item item = container.getItem(slotIdx);
        if (item != null) {
            attachItemVisual(parent, item, x, y, size, z + 1);
        }
    }

    /** Cria um retângulo com o material dado, coloca-o em (x, y, z) e junta-o ao nó. */
    private static Geometry attachQuad(Node parent, String name, float w, float h, Material mat,
            float x, float y, float z) {
        Geometry geom = new Geometry(name, new Quad(w, h));
        geom.setMaterial(mat);
        geom.setLocalTranslation(x, y, z);
        parent.attachChild(geom);
        return geom;
    }

    /** Material Unshaded novo de cor sólida, com transparência quando a cor não é opaca. */
    private Material unshadedMaterial(ColorRGBA color) {
        Material mat = new Material(assetManager, UNSHADED);
        mat.setColor("Color", color);
        if (color.a < 1f) {
            mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        }
        return mat;
    }

    /** Texto com o tamanho relativo à fonte (scale) e a cor dados. */
    private BitmapText createText(String content, float scale, ColorRGBA color) {
        BitmapText text = new BitmapText(font);
        text.setSize(font.getCharSet().getRenderedSize() * scale);
        text.setColor(color);
        text.setText(content);
        return text;
    }

    /**
     * Remove a interface gráfica do contentor da cena 2D (guiNode) quando é
     * fechado.
     */
    private void hideContainerUI() {
        containerHitboxes.clear();
        furnaceFlameFill = null;
        furnaceArrowFill = null;
        furnaceStateIcon = null;
        if (containerNode != null) {
            containerNode.removeFromParent();
            containerNode = null;
        }
    }

    /**
     * Verifica se o estado da hotbar (slot selecionado, itens, quantidades ou
     * resolução) mudou e reconstrói a barra visual apenas quando necessário.
     */
    private void updateHotbarIfNeeded() {
        if (getApplication() == null)
            return;
        Camera cam = getApplication().getCamera();
        boolean changed = hotbarNode == null
                || cam.getWidth() != lastScreenW
                || cam.getHeight() != lastScreenH
                || player.getSelectedSlot() != lastSelectedSlot
                || hotbarItemsChanged(player.getHotbar());
        if (changed) {
            forceRebuildHotbar();
        }
    }

    /** Algum item, quantidade ou durabilidade da hotbar mudou desde o último desenho? */
    private boolean hotbarItemsChanged(Container hotbar) {
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            Item item = hotbar.getItem(i);
            int qty = item != null ? item.getQuantity() : 0;
            if (item != lastHotbarItems[i] || qty != lastHotbarQuantities[i]
                    || durabilityOf(item) != lastHotbarDurability[i]) {
                return true;
            }
        }
        return false;
    }

    /** Guarda o estado atual da hotbar (para detetar alterações) e redesenha-a. */
    private void forceRebuildHotbar() {
        if (getApplication() == null || player == null)
            return;
        Camera cam = getApplication().getCamera();
        Container hotbar = player.getHotbar();

        lastScreenW = cam.getWidth();
        lastScreenH = cam.getHeight();
        lastSelectedSlot = player.getSelectedSlot();
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            Item item = hotbar.getItem(i);
            lastHotbarItems[i] = item;
            lastHotbarQuantities[i] = item != null ? item.getQuantity() : 0;
            lastHotbarDurability[i] = durabilityOf(item);
        }
        rebuildHotbarUI(lastScreenW, hotbar, lastSelectedSlot);
    }

    /**
     * Constrói a barra de acesso rápido (Hotbar) estilo Minecraft no fundo central
     * do ecrã.
     */
    private void rebuildHotbarUI(float screenW, Container hotbar, int selectedSlot) {
        if (hotbarNode != null) {
            hotbarNode.removeFromParent();
        }
        hotbarHitboxes.clear();
        hotbarNode = new Node("HotbarUI");

        int count = hotbar.getSize();
        float barX = hotbarX(screenW, count);
        attachQuad(hotbarNode, "HotbarBG", hotbarWidth(count), HOTBAR_SLOT_SIZE + HOTBAR_PANEL_PADDING * 2,
                unshadedMaterial(new ColorRGBA(0.08f, 0.08f, 0.10f, 0.85f)), barX, HOTBAR_Y, 0);

        Material slotMat = unshadedMaterial(SLOT_COLOR);
        float startX = barX + HOTBAR_PANEL_PADDING;
        float startY = HOTBAR_Y + HOTBAR_PANEL_PADDING;
        for (int i = 0; i < count; i++) {
            float sx = startX + i * (HOTBAR_SLOT_SIZE + HOTBAR_SLOT_PADDING);
            if (i == selectedSlot) {
                attachSelectedBorder(i, sx, startY);
            }
            attachSlot(hotbarNode, hotbarHitboxes, "HotbarSlot_" + i, hotbar, i, sx, startY,
                    HOTBAR_SLOT_SIZE, slotMat, 2);
            attachSlotNumber(i, sx, startY);
        }

        guiNode.attachChild(hotbarNode);
    }

    /** Destaque amarelo à volta do slot selecionado (estilo Minecraft). */
    private void attachSelectedBorder(int slot, float sx, float sy) {
        float size = HOTBAR_SLOT_SIZE + 6f;
        attachQuad(hotbarNode, "HotbarSelected_" + slot, size, size,
                unshadedMaterial(new ColorRGBA(0.95f, 0.85f, 0.25f, 0.95f)), sx - 3f, sy - 3f, 1);
    }

    /** Número do slot (1 a 9) no canto superior esquerdo. */
    private void attachSlotNumber(int slot, float sx, float sy) {
        BitmapText numText = createText(String.valueOf(slot + 1), 0.62f, new ColorRGBA(0.75f, 0.75f, 0.75f, 0.9f));
        numText.setLocalTranslation(sx + 3f, sy + HOTBAR_SLOT_SIZE - 2f, 4);
        hotbarNode.attachChild(numText);
    }

    /** Largura total da hotbar com count slots (inclui as margens do painel). */
    private static float hotbarWidth(int count) {
        return count * HOTBAR_SLOT_SIZE + (count - 1) * HOTBAR_SLOT_PADDING + HOTBAR_PANEL_PADDING * 2;
    }

    /** Posição x da hotbar, centrada no ecrã. */
    private static float hotbarX(float screenW, int count) {
        return (screenW - hotbarWidth(count)) / 2f;
    }

    /**
     * Desenha o ícone texturizado do item (ex: Textures/Blocos/stone.png) e a
     * respetiva quantidade no canto inferior direito do slot.
     * Se for uma ferramenta ou armadura desgastada, desenha também a barra de durabilidade.
     */
    private void attachItemVisual(Node parent, Item item, float sx, float sy, float slotSize, int zBase) {
        attachItemIcon(parent, item, sx, sy, slotSize, zBase);
        // Mostra o contador da pilha (stack) quando a quantidade é superior a 1
        if (item.getQuantity() > 1) {
            BitmapText qtyText = createText(String.valueOf(item.getQuantity()), 0.78f, ColorRGBA.White);
            float qx = sx + slotSize - qtyText.getLineWidth() - 3f;
            qtyText.setLocalTranslation(qx, sy + 14f, zBase + 1);
            parent.attachChild(qtyText);
        }
        attachDurabilityBar(parent, item, sx, sy, slotSize, zBase);
    }

    /** Ícone da textura do item, ou o nome abreviado a amarelo se a textura não existir. */
    private void attachItemIcon(Node parent, Item item, float sx, float sy, float slotSize, int zBase) {
        Material iconMat = getItemIconMaterial(item.getTexturePath());
        if (iconMat != null) {
            float iconSize = slotSize - 12f;
            float offset = (slotSize - iconSize) / 2f;
            attachQuad(parent, "ItemIcon_" + item.getName(), iconSize, iconSize, iconMat,
                    sx + offset, sy + offset, zBase);
            return;
        }
        String itemName = item.getName() != null ? item.getName() : "Item";
        if (itemName.length() > 5)
            itemName = itemName.substring(0, 4) + "..";
        BitmapText itemText = createText(itemName, 0.72f, ColorRGBA.Yellow);
        itemText.setLocalTranslation(sx + 4f, sy + slotSize - 8f, zBase);
        parent.attachChild(itemText);
    }

    /**
     * Barra de durabilidade para ferramentas e armaduras (só aparece quando já têm
     * desgaste): verde acima de 50%, amarela acima de 25%, vermelha abaixo.
     */
    private void attachDurabilityBar(Node parent, Item item, float sx, float sy, float slotSize, int zBase) {
        float durabilityRatio = 1f;
        if (item instanceof ToolItem tool) {
            durabilityRatio = tool.getDurabilityRatio();
        } else if (item instanceof ArmorItem armor) {
            durabilityRatio = armor.getDurabilityRatio();
        }
        if (durabilityRatio >= 1f) return;

        float barW = slotSize - 8f;
        float barH = 4f;
        float bx = sx + 4f;
        float by = sy + 3f;
        attachQuad(parent, "DurabilityBG", barW, barH, getColorMaterial(DURABILITY_BG), bx, by, zBase + 2);

        float fillW = Math.max(1f, barW * Math.max(0f, durabilityRatio));
        ColorRGBA barColor = durabilityRatio > 0.5f
                ? ColorRGBA.Green
                : (durabilityRatio > 0.25f ? ColorRGBA.Yellow : ColorRGBA.Red);
        attachQuad(parent, "DurabilityFill", fillW, barH, getColorMaterial(barColor), bx, by, zBase + 3);
    }

    /** Material Unshaded de cor sólida, criado uma vez por cor e reutilizado (ex. barras de durabilidade). */
    private Material getColorMaterial(ColorRGBA color) {
        Material mat = colorMaterials.get(color);
        if (mat == null) {
            mat = new Material(assetManager, UNSHADED);
            mat.setColor("Color", color);
            if (color.a < 1f) {
                mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
            }
            colorMaterials.put(color.clone(), mat); // cópia: a chave não pode mudar depois
        }
        return mat;
    }

    /**
     * Carrega e guarda em cache o Material 2D para a textura do item com filtro
     * pixel-art.
     */
    private Material getItemIconMaterial(String texturePath) {
        if (texturePath == null)
            return null;
        if (itemIconMaterials.containsKey(texturePath)) {
            return itemIconMaterials.get(texturePath);
        }
        try {
            Texture tex = assetManager.loadTexture(texturePath);
            tex.setMagFilter(Texture.MagFilter.Nearest);
            tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
            Material mat = new Material(assetManager, UNSHADED);
            mat.setTexture("ColorMap", tex);
            // A linha 596 foi adicionada para garantir que a textura do item seja
            // COMPLETAMENTE transparente.
            mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
            itemIconMaterials.put(texturePath, mat);
            return mat;
        } catch (AssetNotFoundException e) {
            itemIconMaterials.put(texturePath, null);
            return null;
        }
    }

    private void rebuildHeldItemUI() {
        hideHeldItemUI();
        if (heldItem == null)
            return;
        heldItemNode = new Node("HeldItemUI");
        attachItemVisual(heldItemNode, heldItem, -20f, -20f, 40f, 10);
        guiNode.attachChild(heldItemNode);
        updateHeldItemPosition();
    }

    private void updateHeldItemPosition() {
        if (heldItemNode == null || getApplication() == null)
            return;
        Vector2f cursor = getApplication().getInputManager().getCursorPosition();
        heldItemNode.setLocalTranslation(cursor.x, cursor.y, 0);
    }

    private void hideHeldItemUI() {
        if (heldItemNode != null) {
            heldItemNode.removeFromParent();
            heldItemNode = null;
        }
    }

    @Override
    protected void cleanup(Application app) {
        if (crosshair != null) {
            crosshair.removeFromParent();
            crosshair = null;
        }
        if (liquidOverlay != null) {
            liquidOverlay.removeFromParent();
            liquidOverlay = null;
        }
        hideContainerUI();
        hideHeldItemUI();
        if (hotbarNode != null) {
            hotbarNode.removeFromParent();
            hotbarNode = null;
        }
        if (healthNode != null) {
            healthNode.removeFromParent();
            healthNode = null;
        }
        for (BitmapText text : new BitmapText[] { killsText, coordsText, dayText }) {
            if (text != null) text.removeFromParent();
        }
        killsText = coordsText = dayText = null;
    }

    /**
     * Gera em runtime a textura pixel-art de um coração.
     * Os pixels interiores com x < filledColumns ficam vermelhos; os restantes
     * ficam "vazios".
     */
    private Material createHeartMaterial(int filledColumns) {
        ColorRGBA outline = new ColorRGBA(0.05f, 0.0f, 0.0f, 1f);
        ColorRGBA red = new ColorRGBA(0.85f, 0.07f, 0.07f, 1f);
        ColorRGBA highlight = new ColorRGBA(1f, 0.55f, 0.55f, 1f);
        ColorRGBA empty = new ColorRGBA(0.22f, 0.10f, 0.10f, 1f);

        int size = HEART_MASK.length;
        ByteBuffer buf = BufferUtils.createByteBuffer(size * size * 4);
        for (int y = 0; y < size; y++) {
            String row = HEART_MASK[size - 1 - y]; // linha 0 da Image é o fundo
            for (int x = 0; x < size; x++) {
                char c = row.charAt(x);
                ColorRGBA col = switch (c) {
                    case '#' -> outline;
                    case 'o' -> x < filledColumns ? red : empty;
                    case 'h' -> x < filledColumns ? highlight : empty;
                    default -> null;
                };
                if (col == null) {
                    buf.put((byte) 0).put((byte) 0).put((byte) 0).put((byte) 0);
                } else {
                    buf.put((byte) (col.r * 255)).put((byte) (col.g * 255))
                            .put((byte) (col.b * 255)).put((byte) (col.a * 255));
                }
            }
        }
        buf.flip();

        Texture2D tex = new Texture2D(new Image(Image.Format.RGBA8, size, size, buf, ColorSpace.Linear));
        tex.setMagFilter(Texture.MagFilter.Nearest);
        tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);

        Material mat = new Material(assetManager, UNSHADED);
        mat.setTexture("ColorMap", tex);
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        return mat;
    }

    /**
     * Só reconstrói a barra de vida quando a vida, a vida máxima ou a resolução
     * mudam.
     */
    private void updateHealthBarIfNeeded() {
        if (getApplication() == null)
            return;
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int screenW = sapp.getCamera().getWidth();
        int screenH = sapp.getCamera().getHeight();
        int health = player.getHealth();
        int maxHealth = player.getMaxHealth();

        if (healthNode != null && health == lastHealth && maxHealth == lastMaxHealth
                && screenW == lastHealthScreenW && screenH == lastHealthScreenH) {
            return;
        }
        lastHealth = health;
        lastMaxHealth = maxHealth;
        lastHealthScreenW = screenW;
        lastHealthScreenH = screenH;
        rebuildHealthBarUI(screenW, health, maxHealth);
    }

    /**
     * Desenha 10 corações por cima da hotbar, alinhados à sua esquerda (estilo
     * Minecraft).
     */
    private void rebuildHealthBarUI(float screenW, int health, int maxHealth) {
        if (healthNode != null) {
            healthNode.removeFromParent();
        }
        if (maxHealth <= 0) {
            healthNode = null;
            return; // sem vida máxima válida não há corações para desenhar
        }
        healthNode = new Node("HealthUI");

        // Mesma geometria da hotbar (ver rebuildHotbarUI)
        int count = player.getHotbar().getSize();
        float startX = hotbarX(screenW, count) + HOTBAR_PANEL_PADDING;
        float startY = HOTBAR_Y + HOTBAR_SLOT_SIZE + HOTBAR_PANEL_PADDING * 2 + 6f;

        float hpPerHeart = maxHealth / (float) HEART_COUNT;
        for (int i = 0; i < HEART_COUNT; i++) {
            float remaining = health - i * hpPerHeart;
            Material mat;
            if (remaining >= hpPerHeart) {
                mat = heartFullMat;
            } else if (remaining > 0) {
                mat = heartHalfMat; // qualquer resto > 0 mostra meio coração
            } else {
                mat = heartEmptyMat;
            }
            Geometry heart = new Geometry("Heart_" + i, new Quad(HEART_SIZE, HEART_SIZE));
            heart.setMaterial(mat);
            heart.setLocalTranslation(startX + i * (HEART_SIZE + HEART_SPACING), startY, 1);
            healthNode.attachChild(heart);
        }

        guiNode.attachChild(healthNode);
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}
