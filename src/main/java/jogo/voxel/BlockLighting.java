package jogo.voxel;

import com.jme3.material.MatParam;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;

import java.util.ArrayList;
import java.util.List;

/**
 * Controla a luminosidade dos blocos (materiais Unshaded não reagem a luzes):
 * escurece a cor de todos os materiais registados.
 */
public final class BlockLighting {
    private static final List<Material> materials = new ArrayList<>();
    private static final List<ColorRGBA> baseColors = new ArrayList<>();
    private static float brightness = 1f;

    private BlockLighting() {}

    /**
     * Regista um material de bloco e aplica-lhe a luminosidade atual.
     *
     * @param m material com parâmetro "Color" (os outros são ignorados)
     */
    public static synchronized void register(Material m) {
        if (m == null || m.getMaterialDef().getMaterialParam("Color") == null) return;
        MatParam p = m.getParam("Color");
        ColorRGBA base = (p != null) ? ((ColorRGBA) p.getValue()).clone() : ColorRGBA.White.clone();
        materials.add(m);
        baseColors.add(base);
        apply(m, base);
    }

    /**
     * Muda a luminosidade de todos os blocos.
     *
     * @param b luminosidade (1 = dia, 0 = preto)
     */
    public static synchronized void setBrightness(float b) {
        brightness = b;
        for (int i = 0; i < materials.size(); i++) {
            apply(materials.get(i), baseColors.get(i));
        }
    }

    private static void apply(Material m, ColorRGBA base) {
        m.setColor("Color", new ColorRGBA(base.r * brightness, base.g * brightness, base.b * brightness, base.a));
    }
}