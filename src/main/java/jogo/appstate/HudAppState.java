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
        int kills = npcs != null ? npcs.getZombieKills() : 0;
        int best = npcs != null ? npcs.getBestZombieKills() : 0;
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
        coordsText.setLocalTranslation(INFO_MARGIN, top - killsText.getLineHeight(), 5);        dayText.setLocalTranslation(screenW - dayText.getLineWidth() - INFO_MARGIN, top, 5);
    }

    private static void setTextIfChanged(BitmapText text, String value) {
        if (!value.equals(text.getText())) {
            text.setText(value);
        }
    }

    /** Cria o filtro de ecrã dos líquidos (escondido), por trás de todo o HUD. */
    private void createLiquidOverlay() {
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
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
        // Só recentra a mira quando a resolução da janela muda
        Camera c = getApplication().getCamera();
        if (c.getWidth() != lastCamW || c.getHeight() != lastCamH) {
            lastCamW = c.getWidth();
            lastCamH = c.getHeight();
            centerCrosshair();
        }

        updateLiquidOverlay(c);

        if (player != null) {
            Container current = player.getOpenContainer();
            Container previous = lastRenderedContainer;
            if (current != lastRenderedContainer) {
                if (current == null && heldItem != null) {
                    boolean collectedAll = player.collectItem(heldItem);
                    if (!collectedAll && previous != null && previous != player.getPersonalInventory()) {
                        if (previous.getSize() == 10) {
                            collectedAll = previous.addItem(heldItem, 9);
                        } else if (FurnaceBlockType.CONTAINER_TITLE.equals(previous.getTitle())
                                && previous.getSize() == FurnaceBlockType.SIZE) {
                            // Na fornalha, não deixa devolver o item agarrado para o slot de resultado (índice 2)
                            collectedAll = previous.addItem(heldItem, 2);
                        } else {
                            collectedAll = previous.addItem(heldItem);
                        }
                    }
                    if (!collectedAll) {
                        // Sem espaço no inventário nem no contentor: mantém o contentor aberto com o
                        // item na mão
                        player.openContainer(previous);
                        showContainerUI(previous);
                        forceRebuildHotbar();
                        rebuildHeldItemUI();
                        return;
                    }
                    heldItem = null;
                    hideHeldItemUI();
                }

                lastRenderedContainer = current;

                if (current != null) {
                    // O contentor acabou de ser aberto: desenha a janela e liberta o rato
                    showContainerUI(current);
                    if (input != null) {
                        input.setMouseCaptured(false);
                        input.consumeUiLeftClickRequested();
                        input.consumeUiRightClickRequested();
                    }
                    if (getApplication() != null) {
                        getApplication().getInputManager().setCursorVisible(true);
                    }
                } else {
                    hideContainerUI();
                    if (input != null) {
                        input.setMouseCaptured(true);
                    }
                    if (getApplication() != null) {
                        getApplication().getInputManager().setCursorVisible(false);
                    }
                }
            }

            // Processa cliques do rato quando um inventário/contentor está aberto
            if (current != null && input != null && !input.isMouseCaptured()) {
                boolean leftClick = input.consumeUiLeftClickRequested();
                boolean rightClick = input.consumeUiRightClickRequested();
                if (leftClick || rightClick) {
                    handleInventoryClick(current, leftClick);
                }
            } else if (input != null) {
                // Limpa cliques residuais ocorridos enquanto o rato estava livre sem UI aberta
                input.consumeUiLeftClickRequested();
                input.consumeUiRightClickRequested();
            }

            // Atualiza os indicadores quando a fornalha está aberta
            updateFurnaceUI(current);

            // Atualiza a posição do ícone do item agarrado pelo cursor
            updateHeldItemPosition();

            // Atualiza a hotbar se houver alterações nos itens, quantidades, slot ou
            // resolução
            updateHotbarIfNeeded();
            updateHealthBarIfNeeded();
            updateInfoTexts();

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
     * Trata cliques com o botão esquerdo/direito sobre os slots do contentor aberto
     * ou da hotbar, permitindo pegar, largar, dividir e empilhar itens ao estilo
     * Minecraft.
     */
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
        showContainerUI(grid);
        forceRebuildHotbar();
        rebuildHeldItemUI();
    }

    private void handleInventoryClick(Container openContainer, boolean isLeftClick) {
        if (getApplication() == null)
            return;
        Vector2f cursor = getApplication().getInputManager().getCursorPosition();

        SlotHitbox hit = findHitboxAt(cursor.x, cursor.y);
        if (hit == null)
            return;

        Container targetContainer = hit.container();
        int slotIdx = hit.slotIndex();
        Item slotItem = targetContainer.getItem(slotIdx);

        boolean isCraftingTable = CraftingTableBlockType.CONTAINER_TITLE.equals(openContainer.getTitle());
        boolean isPersonalInventory = Player.INVENTORY_TITLE.equals(openContainer.getTitle());
        boolean isFurnace = FurnaceBlockType.CONTAINER_TITLE.equals(openContainer.getTitle())
                && openContainer.getSize() == FurnaceBlockType.SIZE;

        if (isCraftingTable && targetContainer == openContainer && slotIdx == CraftingTableBlockType.RESULT_SLOT) {
            handleCraftingResultClick(openContainer, slotItem, CraftingTableBlockType.RESULT_SLOT,
                    CraftingManager::craft, CraftingManager::findMatch);
            return; // Impede colocar itens manualmente no slot 9
        }

        if (isPersonalInventory && targetContainer == openContainer && slotIdx == Player.CRAFT_RESULT_SLOT) {
            handleCraftingResultClick(openContainer, slotItem, Player.CRAFT_RESULT_SLOT,
                    CraftingManager::craftFromInventory, CraftingManager::findInventoryMatch);
            return; // Impede colocar itens manualmente no slot de resultado do inventário
        }

        // Só permite colocar a peça de armadura correspondente nos slots 32..35
        if (isPersonalInventory && targetContainer == openContainer
                && slotIdx >= Player.ARMOR_SLOT_START && slotIdx <= Player.BOOTS_SLOT
                && heldItem != null) {
            if (!(heldItem instanceof ArmorItem armor) || !isMatchingArmorSlot(armor, slotIdx)) {
                return;
            }
        }

        if (isFurnace && targetContainer == openContainer && slotIdx == FurnaceBlockType.RESULT_SLOT) {
            if (slotItem != null) {
                if (heldItem == null) {
                    heldItem = slotItem;
                    openContainer.setItem(FurnaceBlockType.RESULT_SLOT, null);
                } else if (heldItem.canStackWith(slotItem)) {
                    int space = heldItem.getMaxStackSize() - heldItem.getQuantity();
                    int toMove = Math.min(space, slotItem.getQuantity());
                    if (toMove > 0) {
                        heldItem.addQuantity(toMove);
                        slotItem.addQuantity(-toMove);
                        if (slotItem.getQuantity() <= 0) {
                            openContainer.setItem(FurnaceBlockType.RESULT_SLOT, null);
                        }
                    }
                }
                showContainerUI(openContainer);
                forceRebuildHotbar();
                rebuildHeldItemUI();
            }
            return; // Impede colocar itens manualmente no slot de resultado da fornalha
        }

        if (isFurnace && targetContainer == openContainer && slotIdx == FurnaceBlockType.FUEL_SLOT
                && heldItem != null && !SmeltingManager.isFuel(heldItem)) {
            return; // Só permite colocar combustíveis válidos no slot de combustível
        }

        if (isLeftClick) {
            if (heldItem == null) {
                // Pegar na pilha inteira do slot
                if (slotItem != null) {
                    heldItem = slotItem;
                    targetContainer.setItem(slotIdx, null);
                }
            } else {
                if (slotItem == null) {
                    // Colocar a pilha agarrada no slot vazio
                    targetContainer.setItem(slotIdx, heldItem);
                    heldItem = null;
                } else if (slotItem.canStackWith(heldItem) && slotItem.getQuantity() < slotItem.getMaxStackSize()) {
                    // Empilhar no slot existente até ao limite máximo
                    int space = slotItem.getMaxStackSize() - slotItem.getQuantity();
                    int toMove = Math.min(space, heldItem.getQuantity());
                    slotItem.addQuantity(toMove);
                    heldItem.addQuantity(-toMove);
                    if (heldItem.getQuantity() <= 0) {
                        heldItem = null;
                    }
                } else {
                    // Trocar o item agarrado com o item do slot
                    targetContainer.setItem(slotIdx, heldItem);
                    heldItem = slotItem;
                }
            }
        } else {
            // Botão direito: dividir metade (se mão vazia) ou colocar 1 unidade (se a
            // segurar algo)
            if (heldItem == null) {
                if (slotItem != null) {
                    int total = slotItem.getQuantity();
                    int take = (total + 1) / 2;
                    int remain = total - take;
                    heldItem = slotItem.copyWithQuantity(take);
                    if (remain > 0) {
                        slotItem.setQuantity(remain);
                    } else {
                        targetContainer.setItem(slotIdx, null);
                    }
                }
            } else {
                if (slotItem == null) {
                    targetContainer.setItem(slotIdx, heldItem.copyWithQuantity(1));
                    heldItem.addQuantity(-1);
                    if (heldItem.getQuantity() <= 0) {
                        heldItem = null;
                    }
                } else if (slotItem.canStackWith(heldItem) && slotItem.getQuantity() < slotItem.getMaxStackSize()) {
                    slotItem.addQuantity(1);
                    heldItem.addQuantity(-1);
                    if (heldItem.getQuantity() <= 0) {
                        heldItem = null;
                    }
                }
            }
        }

        if (isCraftingTable) {
            openContainer.setItem(CraftingTableBlockType.RESULT_SLOT, CraftingManager.findMatch(openContainer));
        } else if (isPersonalInventory) {
            openContainer.setItem(Player.CRAFT_RESULT_SLOT, CraftingManager.findInventoryMatch(openContainer));
        }

        // Reconstrói as interfaces afetadas para refletir imediatamente a alteração
        showContainerUI(openContainer);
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
     * Constrói dinamicamente a geometria 2D da interface gráfica do contentor.
     * Gera painel de fundo, título, grelha proporcional de slots e instruções de
     * fecho.
     */
    private void showContainerUI(Container container) {
        hideContainerUI();
        if (getApplication() == null)
            return;

        containerNode = new Node("ContainerUI");
        containerHitboxes.clear();

        SimpleApplication sapp = (SimpleApplication) getApplication();
        float screenW = sapp.getCamera().getWidth();
        float screenH = sapp.getCamera().getHeight();

        int size = container.getSize();
        boolean isCraftingTable = CraftingTableBlockType.CONTAINER_TITLE.equals(container.getTitle()) && size == 10;
        boolean isPersonalInventory = Player.INVENTORY_TITLE.equals(container.getTitle())
                && size == Player.PERSONAL_INV_TOTAL_SIZE;
        boolean isFurnace = FurnaceBlockType.CONTAINER_TITLE.equals(container.getTitle()) && size == FurnaceBlockType.SIZE;
        int displaySize = isPersonalInventory ? Player.INV_SIZE : size;

        float slotSize = 44f;
        float slotPadding = 8f;
        float panelPadding = 24f;
        float resultGap = 28f;
        float craftAreaH = isPersonalInventory ? (2 * slotSize + slotPadding + 16f) : 0f;

        // Disposição em grelha: 3x3 + resultado (Mesa), layout vertical com chama/seta (Fornalha), ou até 9 colunas
        int cols = isCraftingTable ? 3 : (displaySize <= 9 ? displaySize : 9);
        int rows = isCraftingTable ? 3 : (int) Math.ceil((double) displaySize / cols);

        float flameAreaH = 28f;
        float arrowGap = 68f;
        float gridW;
        float gridH;
        if (isFurnace) {
            gridW = slotSize + arrowGap + slotSize;
            gridH = slotSize + flameAreaH + slotSize;
        } else {
            gridW = cols * slotSize + (cols - 1) * slotPadding + (isCraftingTable ? resultGap + slotSize : 0f);
            gridH = rows * slotSize + (rows - 1) * slotPadding;
        }

        // Espaço extra por baixo para desenhar o inventário pessoal (27 slots: 3x9) quando se abre um contentor externo
        boolean showPlayerInv = !isPersonalInventory && player != null && player.getPersonalInventory() != null;
        int invCols = 9;
        int invRows = showPlayerInv ? (int) Math.ceil((double) Player.INV_SIZE / invCols) : 0;
        float invGap = 18f;
        float invGridW = showPlayerInv ? (invCols * slotSize + (invCols - 1) * slotPadding) : 0f;
        float invAreaH = showPlayerInv ? (invGap + invRows * slotSize + (invRows - 1) * slotPadding) : 0f;

        float panelW = Math.max(Math.max(gridW, invGridW) + panelPadding * 2, 320f);
        float panelH = gridH + craftAreaH + invAreaH + panelPadding * 2 + 76f; // Espaço extra para cabeçalho e rodapé

        float panelX = (screenW - panelW) / 2f;
        float panelY = (screenH - panelH) / 2f + 24f; // Ligeiramente acima da hotbar

        // 1. Painel de Fundo do Contentor
        Quad bgQuad = new Quad(panelW, panelH);
        Geometry bgGeom = new Geometry("ContainerBG", bgQuad);
        Material bgMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        bgMat.setColor("Color", new ColorRGBA(0.12f, 0.12f, 0.16f, 0.94f));
        bgMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        bgGeom.setMaterial(bgMat);
        bgGeom.setLocalTranslation(panelX, panelY, 0);
        containerNode.attachChild(bgGeom);

        // 2. Título do Contentor
        BitmapText titleText = new BitmapText(font);
        titleText.setSize(font.getCharSet().getRenderedSize() * 1.25f);
        titleText.setColor(ColorRGBA.White);
        titleText.setText(container.getTitle() + " (" + size + " slots)");
        titleText.setLocalTranslation(panelX + panelPadding, panelY + panelH - 12f, 1);
        containerNode.attachChild(titleText);

        // 3. Grelha de Slots
        Material slotMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        slotMat.setColor("Color", new ColorRGBA(0.24f, 0.24f, 0.28f, 0.90f));
        slotMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);

        float startGridX = panelX + (panelW - gridW) / 2f;
        float startGridY = panelY + panelH - 46f - craftAreaH - slotSize;

        if (isFurnace) {
            float inputX = startGridX;
            float inputY = startGridY;
            float fuelX = startGridX;
            float fuelY = startGridY - slotSize - flameAreaH;
            float resultX = startGridX + slotSize + arrowGap;
            float resultY = startGridY - (slotSize + flameAreaH) / 2f;

            // Slots da Fornalha: 0 (input), 1 (combustível), 2 (resultado)
            float[][] coords = {
                { inputX, inputY },
                { fuelX, fuelY },
                { resultX, resultY }
            };
            for (int i = 0; i < FurnaceBlockType.SIZE; i++) {
                float sx = coords[i][0];
                float sy = coords[i][1];

                Geometry slotGeom = new Geometry("FurnaceSlot_" + i, new Quad(slotSize, slotSize));
                slotGeom.setMaterial(slotMat);
                slotGeom.setLocalTranslation(sx, sy, 1);
                containerNode.attachChild(slotGeom);

                containerHitboxes.add(new SlotHitbox(container, i, sx, sy, slotSize));

                Item item = container.getItem(i);
                if (item != null) {
                    attachItemVisual(containerNode, item, sx, sy, slotSize, 2);
                }
            }

            // Indicador de chama (fundo + preenchimento laranja animado na vertical)
            float flameW = 16f;
            float flameH = 20f;
            float flameX = fuelX + (slotSize - flameW) / 2f;
            float flameY = fuelY + slotSize + (flameAreaH - flameH) / 2f;

            Geometry flameBg = new Geometry("FurnaceFlameBG", new Quad(flameW, flameH));
            flameBg.setMaterial(slotMat);
            flameBg.setLocalTranslation(flameX, flameY, 1);
            containerNode.attachChild(flameBg);

            furnaceFlameFill = new Geometry("FurnaceFlameFill", new Quad(flameW, flameH));
            Material flameMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
            flameMat.setColor("Color", ColorRGBA.Orange);
            furnaceFlameFill.setMaterial(flameMat);
            furnaceFlameFill.setLocalTranslation(flameX, flameY, 2);
            containerNode.attachChild(furnaceFlameFill);

            // Indicador de progresso/seta (fundo + preenchimento branco animado na horizontal)
            float arrowW = 44f;
            float arrowH = 12f;
            float arrowX = startGridX + slotSize + (arrowGap - arrowW) / 2f;
            float arrowY = resultY + (slotSize - arrowH) / 2f;

            Geometry arrowBg = new Geometry("FurnaceArrowBG", new Quad(arrowW, arrowH));
            arrowBg.setMaterial(slotMat);
            arrowBg.setLocalTranslation(arrowX, arrowY, 1);
            containerNode.attachChild(arrowBg);

            furnaceArrowFill = new Geometry("FurnaceArrowFill", new Quad(arrowW, arrowH));
            Material arrowMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
            arrowMat.setColor("Color", ColorRGBA.White);
            furnaceArrowFill.setMaterial(arrowMat);
            furnaceArrowFill.setLocalTranslation(arrowX, arrowY, 2);
            containerNode.attachChild(furnaceArrowFill);

            // Ícone da fornalha por cima do resultado: aceso ou apagado
            float stateIconSize = 32f;
            Material stateIconMat = getItemIconMaterial(FURNACE_ICON);
            if (stateIconMat != null) {
                furnaceStateIcon = new Geometry("FurnaceStateIcon", new Quad(stateIconSize, stateIconSize));
                furnaceStateIcon.setMaterial(stateIconMat);
                furnaceStateIcon.setLocalTranslation(resultX + (slotSize - stateIconSize) / 2f,
                        resultY + slotSize + 4f, 2);
                containerNode.attachChild(furnaceStateIcon);
            }

            if (container instanceof FurnaceContainer furnace) {
                lastFurnaceRevision = furnace.getRevision();
                updateFurnaceIndicators(furnace);
            }
        } else {
            for (int i = 0; i < displaySize; i++) {
                float sx;
                float sy;
                if (isCraftingTable && i == CraftingTableBlockType.RESULT_SLOT) {
                    sx = startGridX + 3 * (slotSize + slotPadding) - slotPadding + resultGap;
                    sy = startGridY - (slotSize + slotPadding);
                } else {
                    int col = i % cols;
                    int row = i / cols;
                    sx = startGridX + col * (slotSize + slotPadding);
                    sy = startGridY - row * (slotSize + slotPadding);
                }

                Quad slotQuad = new Quad(slotSize, slotSize);
                Geometry slotGeom = new Geometry("Slot_" + i, slotQuad);
                slotGeom.setMaterial(slotMat);
                slotGeom.setLocalTranslation(sx, sy, 1);
                containerNode.attachChild(slotGeom);

                containerHitboxes.add(new SlotHitbox(container, i, sx, sy, slotSize));

                Item item = container.getItem(i);
                if (item != null) {
                    attachItemVisual(containerNode, item, sx, sy, slotSize, 2);
                }
            }
        }

        if (isPersonalInventory) {
            // 0. Slots de Armadura (slots 32, 33, 34, 35) em linha no topo esquerdo
            float armorStartX = panelX + panelPadding;
            float armorY = panelY + panelH - 46f - slotSize - (slotSize + slotPadding) / 2f;
            String[] armorLabels = { "C", "P", "L", "B" }; // Capacete, Peitoral, Calças (Leggings), Botas

            for (int i = 0; i < 4; i++) {
                int slotIdx = Player.ARMOR_SLOT_START + i;
                float sx = armorStartX + i * (slotSize + slotPadding);

                Geometry slotGeom = new Geometry("ArmorSlot_" + i, new Quad(slotSize, slotSize));
                slotGeom.setMaterial(slotMat);
                slotGeom.setLocalTranslation(sx, armorY, 1);
                containerNode.attachChild(slotGeom);

                containerHitboxes.add(new SlotHitbox(container, slotIdx, sx, armorY, slotSize));

                Item armorItem = container.getItem(slotIdx);
                if (armorItem != null) {
                    attachItemVisual(containerNode, armorItem, sx, armorY, slotSize, 2);
                } else {
                    BitmapText label = new BitmapText(font);
                    label.setSize(font.getCharSet().getRenderedSize() * 0.9f);
                    label.setColor(new ColorRGBA(0.6f, 0.6f, 0.65f, 0.6f));
                    label.setText(armorLabels[i]);
                    float lx = sx + (slotSize - label.getLineWidth()) / 2f;
                    float ly = armorY + (slotSize + label.getLineHeight()) / 2f;
                    label.setLocalTranslation(lx, ly, 2);
                    containerNode.attachChild(label);
                }
            }

            // 1. Grelha 2x2 (slots 27, 28, 29, 30) no topo direito
            float craftStartX = panelX + panelW - panelPadding - (3 * slotSize + 2 * slotPadding + 24f);
            float craftStartY = panelY + panelH - 46f - slotSize;

            for (int i = 0; i < 4; i++) {
                int slotIdx = Player.CRAFT_GRID_START + i;
                int col = i % 2;
                int row = i / 2;
                float sx = craftStartX + col * (slotSize + slotPadding);
                float sy = craftStartY - row * (slotSize + slotPadding);

                Geometry slotGeom = new Geometry("InvCraftSlot_" + i, new Quad(slotSize, slotSize));
                slotGeom.setMaterial(slotMat);
                slotGeom.setLocalTranslation(sx, sy, 1);
                containerNode.attachChild(slotGeom);

                containerHitboxes.add(new SlotHitbox(container, slotIdx, sx, sy, slotSize));

                Item item = container.getItem(slotIdx);
                if (item != null) {
                    attachItemVisual(containerNode, item, sx, sy, slotSize, 2);
                }
            }

            // 2. Slot de Resultado (slot 31) à direita da grelha 2x2
            float resX = craftStartX + 2 * (slotSize + slotPadding) + 20f;
            float resY = craftStartY - (slotSize + slotPadding) / 2f;

            Geometry resGeom = new Geometry("InvCraftResult", new Quad(slotSize, slotSize));
            resGeom.setMaterial(slotMat);
            resGeom.setLocalTranslation(resX, resY, 1);
            containerNode.attachChild(resGeom);

            containerHitboxes.add(new SlotHitbox(container, Player.CRAFT_RESULT_SLOT, resX, resY, slotSize));

            Item resItem = container.getItem(Player.CRAFT_RESULT_SLOT);
            if (resItem != null) {
                attachItemVisual(containerNode, resItem, resX, resY, slotSize, 2);
            }
        } else if (showPlayerInv) {
            // Desenha os 27 slots do inventário pessoal por baixo do contentor externo (ex.: Crafting Table, Baú ou Fornalha)
            Container personalInv = player.getPersonalInventory();
            float invStartX = panelX + (panelW - invGridW) / 2f;
            float invStartY = startGridY - gridH - invGap;

            for (int i = 0; i < Player.INV_SIZE; i++) {
                int col = i % invCols;
                int row = i / invCols;
                float sx = invStartX + col * (slotSize + slotPadding);
                float sy = invStartY - row * (slotSize + slotPadding);

                Geometry slotGeom = new Geometry("PlayerInvSlot_" + i, new Quad(slotSize, slotSize));
                slotGeom.setMaterial(slotMat);
                slotGeom.setLocalTranslation(sx, sy, 1);
                containerNode.attachChild(slotGeom);

                containerHitboxes.add(new SlotHitbox(personalInv, i, sx, sy, slotSize));

                Item item = personalInv.getItem(i);
                if (item != null) {
                    attachItemVisual(containerNode, item, sx, sy, slotSize, 2);
                }
            }
        }

        // 4. Rodapé com instruções
        BitmapText footerText = new BitmapText(font);
        footerText.setSize(font.getCharSet().getRenderedSize() * 0.85f);
        footerText.setColor(new ColorRGBA(0.8f, 0.8f, 0.8f, 1f));
        footerText.setText("Clique esq: mover/juntar | Clique dir: dividir/1 | [E] Fechar");
        float footX = panelX + (panelW - footerText.getLineWidth()) / 2f;
        footerText.setLocalTranslation(footX, panelY + 20f, 1);
        containerNode.attachChild(footerText);

        guiNode.attachChild(containerNode);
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
     * resolução) mudou
     * e reconstrói a barra visual apenas quando necessário.
     */
    private void updateHotbarIfNeeded() {
        if (getApplication() == null)
            return;
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int screenW = sapp.getCamera().getWidth();
        int screenH = sapp.getCamera().getHeight();
        int selected = player.getSelectedSlot();
        Container hotbar = player.getHotbar();

        boolean changed = (hotbarNode == null)
                || (screenW != lastScreenW)
                || (screenH != lastScreenH)
                || (selected != lastSelectedSlot);

        if (!changed) {
            for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
                Item item = hotbar.getItem(i);
                int qty = item != null ? item.getQuantity() : 0;
                if (item != lastHotbarItems[i] || qty != lastHotbarQuantities[i]
                        || durabilityOf(item) != lastHotbarDurability[i]) {
                    changed = true;
                    break;
                }
            }
        }

        if (changed) {
            lastScreenW = screenW;
            lastScreenH = screenH;
            lastSelectedSlot = selected;
            for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
                Item item = hotbar.getItem(i);
                lastHotbarItems[i] = item;
                lastHotbarQuantities[i] = item != null ? item.getQuantity() : 0;
                lastHotbarDurability[i] = durabilityOf(item);
            }
            rebuildHotbarUI(screenW, screenH, hotbar, selected);
        }
    }

    private void forceRebuildHotbar() {
        if (getApplication() == null || player == null)
            return;
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int screenW = sapp.getCamera().getWidth();
        int screenH = sapp.getCamera().getHeight();
        Container hotbar = player.getHotbar();
        int selected = player.getSelectedSlot();

        lastScreenW = screenW;
        lastScreenH = screenH;
        lastSelectedSlot = selected;
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            Item item = hotbar.getItem(i);
            lastHotbarItems[i] = item;
            lastHotbarQuantities[i] = item != null ? item.getQuantity() : 0;
            lastHotbarDurability[i] = durabilityOf(item);
        }
        rebuildHotbarUI(screenW, screenH, hotbar, selected);
    }

    /**
     * Constrói a barra de acesso rápido (Hotbar) estilo Minecraft no fundo central
     * do ecrã.
     */
    private void rebuildHotbarUI(float screenW, float screenH, Container hotbar, int selectedSlot) {
        if (hotbarNode != null) {
            hotbarNode.removeFromParent();
            hotbarNode = null;
        }
        hotbarHitboxes.clear();

        hotbarNode = new Node("HotbarUI");
        int count = hotbar.getSize();
        float slotSize = 44f;
        float slotPadding = 6f;
        float panelPadding = 8f;

        float barW = count * slotSize + (count - 1) * slotPadding + panelPadding * 2;
        float barH = slotSize + panelPadding * 2;
        float barX = (screenW - barW) / 2f;
        float barY = 14f;

        // Fundo da hotbar
        Geometry bgGeom = new Geometry("HotbarBG", new Quad(barW, barH));
        Material bgMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        bgMat.setColor("Color", new ColorRGBA(0.08f, 0.08f, 0.10f, 0.85f));
        bgMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        bgGeom.setMaterial(bgMat);
        bgGeom.setLocalTranslation(barX, barY, 0);
        hotbarNode.attachChild(bgGeom);

        Material slotMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        slotMat.setColor("Color", new ColorRGBA(0.24f, 0.24f, 0.28f, 0.90f));
        slotMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);

        Material selectedBorderMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        selectedBorderMat.setColor("Color", new ColorRGBA(0.95f, 0.85f, 0.25f, 0.95f));
        selectedBorderMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);

        float startX = barX + panelPadding;
        float startY = barY + panelPadding;

        for (int i = 0; i < count; i++) {
            float sx = startX + i * (slotSize + slotPadding);

            // Destaque visual do slot selecionado (estilo Minecraft)
            if (i == selectedSlot) {
                Geometry borderGeom = new Geometry("HotbarSelected_" + i, new Quad(slotSize + 6f, slotSize + 6f));
                borderGeom.setMaterial(selectedBorderMat);
                borderGeom.setLocalTranslation(sx - 3f, startY - 3f, 1);
                hotbarNode.attachChild(borderGeom);
            }

            Geometry slotGeom = new Geometry("HotbarSlot_" + i, new Quad(slotSize, slotSize));
            slotGeom.setMaterial(slotMat);
            slotGeom.setLocalTranslation(sx, startY, 2);
            hotbarNode.attachChild(slotGeom);

            hotbarHitboxes.add(new SlotHitbox(hotbar, i, sx, startY, slotSize));

            // Número do slot (1 a 9) no canto superior esquerdo
            BitmapText numText = new BitmapText(font);
            numText.setSize(font.getCharSet().getRenderedSize() * 0.62f);
            numText.setColor(new ColorRGBA(0.75f, 0.75f, 0.75f, 0.9f));
            numText.setText(String.valueOf(i + 1));
            numText.setLocalTranslation(sx + 3f, startY + slotSize - 2f, 4);
            hotbarNode.attachChild(numText);

            // Textura e quantidade do item, se o slot estiver ocupado
            Item item = hotbar.getItem(i);
            if (item != null) {
                attachItemVisual(hotbarNode, item, sx, startY, slotSize, 3);
            }
        }

        guiNode.attachChild(hotbarNode);
    }

    /**
     * Desenha o ícone texturizado do item (ex: Textures/Blocos/stone.png) e a
     * respetiva quantidade no canto inferior direito do slot.
     * Se for uma ferramenta ou armadura desgastada, desenha também a barra de durabilidade.
     */
    private void attachItemVisual(Node parent, Item item, float sx, float sy, float slotSize, int zBase) {
        Material iconMat = getItemIconMaterial(item.getTexturePath());
        float iconSize = slotSize - 12f;
        float ix = sx + (slotSize - iconSize) / 2f;
        float iy = sy + (slotSize - iconSize) / 2f;

        if (iconMat != null) {
            Geometry iconGeom = new Geometry("ItemIcon_" + item.getName(), new Quad(iconSize, iconSize));
            iconGeom.setMaterial(iconMat);
            iconGeom.setLocalTranslation(ix, iy, zBase);
            parent.attachChild(iconGeom);
        } else {
            BitmapText itemText = new BitmapText(font);
            itemText.setSize(font.getCharSet().getRenderedSize() * 0.72f);
            itemText.setColor(ColorRGBA.Yellow);
            String itemName = item.getName() != null ? item.getName() : "Item";
            if (itemName.length() > 5)
                itemName = itemName.substring(0, 4) + "..";
            itemText.setText(itemName);
            itemText.setLocalTranslation(sx + 4f, sy + slotSize - 8f, zBase);
            parent.attachChild(itemText);
        }

        // Mostra o contador da pilha (stack) quando a quantidade é superior a 1
        if (item.getQuantity() > 1) {
            BitmapText qtyText = new BitmapText(font);
            qtyText.setSize(font.getCharSet().getRenderedSize() * 0.78f);
            qtyText.setColor(ColorRGBA.White);
            String qtyStr = String.valueOf(item.getQuantity());
            qtyText.setText(qtyStr);
            float qx = sx + slotSize - qtyText.getLineWidth() - 3f;
            float qy = sy + 14f;
            qtyText.setLocalTranslation(qx, qy, zBase + 1);
            parent.attachChild(qtyText);
        }

        // Barra de durabilidade para ferramentas e armaduras (só aparece quando já têm desgaste)
        float durabilityRatio = 1f;
        if (item instanceof ToolItem tool) {
            durabilityRatio = tool.getDurabilityRatio();
        } else if (item instanceof ArmorItem armor) {
            durabilityRatio = armor.getDurabilityRatio();
        }

        if (durabilityRatio < 1f) {
            float barW = slotSize - 8f;
            float barH = 4f;
            float bx = sx + 4f;
            float by = sy + 3f;

            // Fundo escuro da barra
            Geometry bgBar = new Geometry("DurabilityBG", new Quad(barW, barH));
            bgBar.setMaterial(getColorMaterial(DURABILITY_BG));
            bgBar.setLocalTranslation(bx, by, zBase + 2);
            parent.attachChild(bgBar);

            // Preenchimento colorido (verde > 50%, amarelo > 25%, vermelho <= 25%)
            float fillW = Math.max(1f, barW * Math.max(0f, durabilityRatio));
            ColorRGBA barColor = durabilityRatio > 0.5f
                    ? ColorRGBA.Green
                    : (durabilityRatio > 0.25f ? ColorRGBA.Yellow : ColorRGBA.Red);

            Geometry fillBar = new Geometry("DurabilityFill", new Quad(fillW, barH));
            fillBar.setMaterial(getColorMaterial(barColor));
            fillBar.setLocalTranslation(bx, by, zBase + 3);
            parent.attachChild(fillBar);
        }
    }

    /** Material Unshaded de cor sólida, criado uma vez por cor e reutilizado (ex. barras de durabilidade). */
    private Material getColorMaterial(ColorRGBA color) {
        Material mat = colorMaterials.get(color);
        if (mat == null) {
            mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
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
            Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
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

        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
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
        float slotSize = 44f, slotPadding = 6f, panelPadding = 8f;
        float barW = count * slotSize + (count - 1) * slotPadding + panelPadding * 2;
        float barH = slotSize + panelPadding * 2;
        float barX = (screenW - barW) / 2f;
        float barY = 14f;

        float startX = barX + panelPadding;
        float startY = barY + barH + 6f;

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
