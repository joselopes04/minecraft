package jogo.voxel;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolItem;
import jogo.gameobject.item.ToolType;
import jogo.util.ProcTextures;

/**
 * Tipo de bloco do mundo voxel (terra, pedra, água, ...). Define as propriedades físicas
 * (sólido, líquido, gravidade), como se parte (dureza, ferramenta) e o material de cada face.
 * Há uma só instância por tipo, registada na {@link VoxelPalette}.
 */
public abstract class VoxelBlockType {
    private final String name;
    private final boolean multiTexture;

    // Cache: um único Material por textura, partilhado por todas as chunks
    private final Map<String, Material> materialCache = new HashMap<>();
    // Cache: caminho da textura escolhido para cada face (evita getResource repetido)
    private final Map<MeshBuilder.Face, String> facePathCache = new EnumMap<>(MeshBuilder.Face.class);

    /**
     * Cria um tipo de bloco com a mesma textura em todas as faces.
     *
     * @param name nome do bloco (define a textura e o item)
     */
    protected VoxelBlockType(String name) {
        this(name, false);
    }

    /**
     * Cria um tipo de bloco.
     *
     * @param name nome do bloco (define a textura e o item)
     * @param multiTexture true para usar uma textura por face (_top, _side, _front, _bottom)
     * @throws NullPointerException se name for null
     */
    protected VoxelBlockType(String name, boolean multiTexture) {
        this.name = Objects.requireNonNull(name, "name"); // o nome define a textura e o item
        this.multiTexture = multiTexture;
    }

    /**
     * Devolve o nome do bloco.
     *
     * @return o nome (ex.: "dirt", "oak_planks")
     */
    public String getName() {
        return name;
    }

    /**
     * Diz se o bloco é fisicamente sólido (tem colisão).
     *
     * @return true por omissão
     */
    public boolean isSolid() { return true; }

    /**
     * Diz se o bloco é um líquido (água, lava).
     *
     * @return false por omissão
     */
    public boolean isLiquid() { return false; }

    /**
     * Diz se o bloco deixa passar luz/visão.
     *
     * @return true se não for opaco
     */
    public boolean isTransparent() { return !isOpaque(); }


    /**
     * Diz se o bloco cai quando a célula de baixo está livre (ar/líquido).
     *
     * @return false por omissão
     */
    public boolean hasGravity() { return false; }

    /**
     * Diz se o bloco pode ser partido (não pode, por ex., a bedrock).
     *
     * @return true por omissão
     */
    public boolean isBreakable() { return true; }

    /** Valor de getRequiredTier() quando o bloco parte sem ferramenta. */
    public static final int NO_TOOL_REQUIRED = -1;

    /**
     * Cliques para partir à mão ou com a ferramenta errada. As subclasses redefinem.
     *
     * @return número de cliques
     */
    public int getHardness() { return BlockConfig.Mining.CLICKS_OTHER; }

    /**
     * Ferramenta que acelera este bloco.
     *
     * @return a ferramenta, ou null se nenhuma ajudar
     */
    public ToolType getPreferredTool() { return null; }

    /**
     * Nível mínimo da ferramenta preferida (NO_TOOL_REQUIRED = parte à mão).
     * Se não for NO_TOOL_REQUIRED, getPreferredTool() tem de devolver uma ferramenta
     * (validado em VoxelPalette.register()).
     *
     * @return o nível mínimo, ou NO_TOOL_REQUIRED
     */
    public int getRequiredTier() { return NO_TOOL_REQUIRED; }

    /** Valor devolvido por clicksToBreak() quando o bloco não pode ser partido com o item na mão. */
    public static final int CANNOT_BREAK = -1;

    /**
     * Template Method: cliques para partir este bloco com o item na mão.
     * Usa os 3 métodos acima, que cada bloco redefine.
     *
     * @param held item na mão do jogador (null = mão vazia)
     * @return número de cliques, ou CANNOT_BREAK se não parte
     */
    public final int clicksToBreak(Item held) {
        if (!isBreakable()) return CANNOT_BREAK;            // ex. bedrock
        ToolItem tool = (held instanceof ToolItem t) ? t : null;
        if (tool != null && tool.getType() == ToolType.SWORD) return CANNOT_BREAK; // a espada não parte blocos

        boolean rightTool = tool != null && tool.getType() == getPreferredTool();
        if (getRequiredTier() != NO_TOOL_REQUIRED
                && (!rightTool || tool.getMaterial().miningTier() < getRequiredTier())) {
            return CANNOT_BREAK;                            // ferramenta em falta ou fraca demais
        }
        if (rightTool) {
            return Math.max(1, (int) Math.ceil(getHardness() / tool.getMiningSpeed()));
        }
        return getHardness();
    }

    /**
     * Se false, o bloco tem partes transparentes (folhas, cacto, vidro) e os blocos
     * vizinhos continuam a desenhar a face que está encostada a ele.
     *
     * @return true por omissão
     */
    public boolean isOpaque() { return true; }

    /**
     * Recuo das 4 faces laterais para dentro do bloco.
     *
     * @return recuo em blocos (0 = cubo completo)
     */
    public float getSideInset() { return 0f; }

    /**
     * Devolve o item que o jogador recebe ao partir este bloco.
     * Por omissão o bloco não dá nenhum item; as subclasses fazem override.
     *
     * @return o item a dar ao jogador, ou null se o bloco não der nada
     */
    public Item createDrop() {
        return null;
    }

    /**
     * Material de uma face. Com uma textura por face, procura a mais específica que exista
     * (ex.: _top, senão a textura base).
     *
     * @param assetManager para carregar a textura
     * @param face face do bloco
     * @return o material (partilhado entre chunks)
     */
    public Material getMaterial(AssetManager assetManager, MeshBuilder.Face face) {
        if (!multiTexture) {
            return getMaterial(assetManager);
        }
        String path = facePathCache.computeIfAbsent(face, f -> resolveFacePath(assetManager, f));
        return cachedMaterial(assetManager, path);
    }

    /**
     * Material com a textura base do bloco ({@code Textures/Blocos/<nome>.png}).
     *
     * @param assetManager para carregar a textura
     * @return o material (partilhado entre chunks)
     */
    public Material getMaterial(AssetManager assetManager) {
        return cachedMaterial(assetManager, "Textures/Blocos/" + getName().toLowerCase() + ".png");
    }

    private String resolveFacePath(AssetManager assetManager, MeshBuilder.Face face) {
        String base = "Textures/Blocos/" + getName().toLowerCase();
        return switch (face) {
            case PY -> firstExisting(assetManager, base + "_top.png", base + ".png");
            case NY -> firstExisting(assetManager, base + "_bottom.png", base + "_top.png", base + ".png");
            case PZ -> firstExisting(assetManager, base + "_front.png", base + "_side.png", base + ".png");
            case PX, NX, NZ -> firstExisting(assetManager, base + "_side.png", base + ".png");
        };
    }

    /**
     * Carrega o material só na primeira vez; depois devolve sempre a mesma instância.
     *
     * @param assetManager para carregar a textura
     * @param texturePath caminho da textura
     * @return o material em cache
     */
    protected Material cachedMaterial(AssetManager assetManager, String texturePath) {
        Material m = materialCache.get(texturePath);
        if (m == null) {
            m = loadBlockMaterial(assetManager, texturePath); // Cutout/Liquid continuam a personalizar aqui
            materialCache.put(texturePath, m);
            BlockLighting.register(m); // dia/noite: o material passa a seguir a luminosidade global
        }
        return m;
    }

    private String firstExisting(AssetManager assetManager, String... paths) {
        for (String path : paths) {
            if (VoxelBlockType.class.getClassLoader().getResource(path) != null) {
                    return path;
            }
        }
        return paths[paths.length - 1];
    }

    /**
     * Cria o material Unshaded do bloco (pixel art, sem suavização); usa a textura de fallback
     * se a textura não existir. As subclasses podem personalizá-lo (ex.: transparência dos líquidos).
     *
     * @param assetManager para carregar a textura
     * @param texturePath caminho da textura
     * @return o material, ou null se não houver textura nenhuma
     */
    protected Material loadBlockMaterial(AssetManager assetManager, String texturePath) {
        Texture tex;
        try {
            tex = assetManager.loadTexture(texturePath);
        } catch (AssetNotFoundException e) {
            tex = getDefaultTexture();
        }

        if (tex == null) {
            return null;
        }
        // Pixel art: sem suavização, também na textura de fallback
        tex.setMagFilter(Texture.MagFilter.Nearest);
        tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);

        Material m = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        m.setTexture("ColorMap", tex);
        m.setBoolean("VertexColor", true);
        if (!isOpaque()) {
            m.setFloat("AlphaDiscardThreshold", 0.5f); // folhas, cacto: pixels transparentes não são desenhados
        }
        return m;

    }
    /**
     * Textura usada quando a do bloco não existe.
     *
     * @return xadrez acinzentado
     */
    protected Texture getDefaultTexture() {
        // Fallback genérico xadrez acinzentado
        return ProcTextures.checker(128, 4, ColorRGBA.Gray, ColorRGBA.DarkGray);
    }

    /**
     * Material do bloco numa posição (por omissão igual em todas as posições).
     *
     * @param assetManager para carregar a textura
     * @param blockPos posição do bloco
     * @return o material base do bloco
     */
    public Material getMaterial(AssetManager assetManager, jogo.framework.math.Vec3 blockPos) {
        return getMaterial(assetManager);
    }
}