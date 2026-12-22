package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;

import jogo.voxel.VoxelBlockType;

public abstract class LiquidBlockType extends VoxelBlockType {
    private final float opacity;
    private final ColorRGBA screenTint;

    protected LiquidBlockType(String name, float opacity, ColorRGBA screenTint) {
        super(name, false);
        this.opacity = opacity;
        this.screenTint = screenTint;
    }

    @Override
    public boolean isSolid() {
        return false; // O jogador atravessa o líquido (sem colisão física)
    }

    public boolean isLiquid() {
        return true;
    }

    @Override
    public boolean isBreakable() {
        return false; // Só se apanha com o balde, não se parte à mão/picareta
    }

    @Override
    protected Material loadBlockMaterial(AssetManager assetManager, String texturePath) {
        Material m = super.loadBlockMaterial(assetManager, texturePath);
        if (m != null && opacity < 1.0f) {
            ColorRGBA tint = new ColorRGBA(1f, 1f, 1f, opacity);

            // "Color" para Unshaded.j3md; "Diffuse" como fallback para Lighting.j3md
            if (m.getMaterialDef().getMaterialParam("Color") != null) {
                m.setColor("Color", tint);
            } else if (m.getMaterialDef().getMaterialParam("Diffuse") != null) {
                m.setColor("Diffuse", tint);
            }

            m.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
            m.getAdditionalRenderState().setDepthWrite(false);
        }
        return m;
    }

    /** Cor do filtro que cobre o ecrã quando a câmara está dentro do líquido. */
    public ColorRGBA getScreenTint() {
        return screenTint;
    }

    public boolean isTransparent() {
        return opacity < 1.0f;
    }
}
