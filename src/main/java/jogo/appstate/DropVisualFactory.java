package jogo.appstate;

import java.util.HashMap;
import java.util.Map;

import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Texture;

import jogo.gameobject.item.Item;
import jogo.voxel.BlockLighting;
import jogo.voxel.MeshBuilder;
import jogo.voxel.VoxelBlockType;
import jogo.voxel.VoxelPalette;

/**
 * Cria o aspeto 3D dos itens largados no chão.
 * Itens que são blocos aparecem como mini-blocos, com as texturas do próprio bloco;
 * os restantes (baldes, ferramentas, lingotes...) aparecem como o seu ícone, plano.
 */
public class DropVisualFactory {
    private static final float BLOCK_SIZE = 0.3f;
    private static final float SPRITE_SIZE = 0.45f;

    private final AssetManager assetManager;
    private final VoxelPalette palette;
    // Um só Material por textura, partilhado por todos os itens iguais
    private final Map<String, Material> spriteMaterials = new HashMap<>();

    /**
     * Cria a fábrica de visuais.
     *
     * @param assetManager para carregar as texturas
     * @param palette tipos de bloco (para os itens que são blocos)
     */
    public DropVisualFactory(AssetManager assetManager, VoxelPalette palette) {
        this.assetManager = assetManager;
        this.palette = palette;
    }

    /**
     * Cria o visual do item, centrado na origem para poder rodar sobre si próprio.
     *
     * @param item item largado
     * @return nó com o mini-bloco ou o ícone do item
     */
    public Spatial create(Item item) {
        Node visual = new Node("Drop_" + item.getName());
        if (item.getBlockId() >= 0) {
            visual.attachChild(createMiniBlock(palette.get(item.getBlockId())));
        } else {
            visual.attachChild(createSprite(item.getTexturePath()));
        }
        return visual;
    }

    private Spatial createMiniBlock(VoxelBlockType type) {
        Node block = new Node("MiniBlock");
        for (MeshBuilder.Face face : MeshBuilder.Face.values()) {
            MeshBuilder builder = new MeshBuilder();
            builder.addVoxelFace(0, 0, 0, face, type.getSideInset());
            Geometry geom = new Geometry(face.name(), builder.build());
            geom.setMaterial(type.getMaterial(assetManager, face));
            block.attachChild(geom);
        }
        block.setLocalScale(BLOCK_SIZE);
        block.setLocalTranslation(-BLOCK_SIZE / 2f, -BLOCK_SIZE / 2f, -BLOCK_SIZE / 2f);
        return block;
    }

    private Spatial createSprite(String texturePath) {
        Geometry sprite = new Geometry("Sprite", new Quad(SPRITE_SIZE, SPRITE_SIZE));
        sprite.setMaterial(spriteMaterials.computeIfAbsent(texturePath, this::loadSpriteMaterial));
        sprite.setLocalTranslation(-SPRITE_SIZE / 2f, -SPRITE_SIZE / 2f, 0f);
        return sprite;
    }

    private Material loadSpriteMaterial(String texturePath) {
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        try {
            Texture tex = assetManager.loadTexture(texturePath);
            tex.setMagFilter(Texture.MagFilter.Nearest);
            tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
            mat.setTexture("ColorMap", tex);
            mat.setFloat("AlphaDiscardThreshold", 0.5f); // não desenha o fundo transparente do ícone
        } catch (AssetNotFoundException e) {
            System.err.println("Textura de item em falta: " + texturePath);
            mat.setColor("Color", ColorRGBA.Yellow);
        }
        mat.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off); // visível dos dois lados
        BlockLighting.register(mat); // escurece à noite, como os blocos
        return mat;
    }
}
