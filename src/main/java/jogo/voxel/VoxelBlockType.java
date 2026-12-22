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

public abstract class VoxelBlockType {
    private final String name;
    private final boolean multiTexture;

    // Cache: um único Material por textura, partilhado por todas as chunks
    private final Map<String, Material> materialCache = new HashMap<>();
    // Cache: caminho da textura escolhido para cada face (evita getResource repetido)
    private final Map<MeshBuilder.Face, String> facePathCache = new EnumMap<>(MeshBuilder.Face.class);

    protected VoxelBlockType(String name) {
        this(name, false);
    }

    protected VoxelBlockType(String name, boolean multiTexture) {
        this.name = Objects.requireNonNull(name, "name"); // o nome define a textura e o item
        this.multiTexture = multiTexture;
    }

    public String getName() {
        return name;
    }

        /** Whether this block is physically solid (collides/occludes). */
    public boolean isSolid() { return true; }

    /** Se true, o bloco é um líquido (água, lava). */
    public boolean isLiquid() { return false; }

    /** Se true, o bloco deixa passar luz/visão. */
    public boolean isTransparent() { return !isOpaque(); }


    /** Se true, o bloco cai quando a célula de baixo está livre (ar/líquido). */
    public boolean hasGravity() { return false; }

    /** Se false, o bloco não pode ser partido (ex. bedrock). */
    public boolean isBreakable() { return true; }

    /** Valor de getRequiredTier() quando o bloco parte sem ferramenta. */
    public static final int NO_TOOL_REQUIRED = -1;

    /** Cliques para partir à mão ou com a ferramenta errada. As subclasses redefinem. */
    public int getHardness() { return BlockConfig.Mining.CLICKS_OTHER; }

    /** Ferramenta que acelera este bloco (null = nenhuma). */
    public ToolType getPreferredTool() { return null; }

    /**
     * Nível mínimo da ferramenta preferida (NO_TOOL_REQUIRED = parte à mão).
     * Se não for NO_TOOL_REQUIRED, getPreferredTool() tem de devolver uma ferramenta
     * (validado em VoxelPalette.register()).
     */
    public int getRequiredTier() { return NO_TOOL_REQUIRED; }

    /** Valor devolvido por clicksToBreak() quando o bloco não pode ser partido com o item na mão. */
    public static final int CANNOT_BREAK = -1;

    /**
     * Template Method: cliques para partir este bloco com o item na mão.
     * Usa os 3 métodos acima, que cada bloco redefine.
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
     */
    public boolean isOpaque() { return true; }

    /** Recuo das 4 faces laterais para dentro do bloco (0 = cubo completo). */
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

    public Material getMaterial(AssetManager assetManager, MeshBuilder.Face face) {
        if (!multiTexture) {
            return getMaterial(assetManager);
        }
        String path = facePathCache.computeIfAbsent(face, f -> resolveFacePath(assetManager, f));
        return cachedMaterial(assetManager, path);
    }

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

    /** Carrega o material só na primeira vez; depois devolve sempre a mesma instância. */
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
    protected Texture getDefaultTexture() {
        // Fallback genérico xadrez acinzentado
        return ProcTextures.checker(128, 4, ColorRGBA.Gray, ColorRGBA.DarkGray);
    }

    public Material getMaterial(AssetManager assetManager, jogo.framework.math.Vec3 blockPos) {
        return getMaterial(assetManager);
    }
}