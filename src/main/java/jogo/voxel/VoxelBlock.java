package jogo.voxel;

import java.util.Objects;

/**
 * Bloco simples (nome e se é sólido), imutável; os iguais em nome e solidez são equals.
 */
public class VoxelBlock {
    private final String name;
    private final boolean solid;

    VoxelBlock(String name, boolean solid) {
        this.name = name;
        this.solid = solid;
    }

    /**
     * Devolve o nome do bloco.
     *
     * @return o nome
     */
    public String getName() { return name; }

    /**
     * Diz se o bloco é sólido.
     *
     * @return true se for sólido
     */
    public boolean isSolid() { return solid; }
    

    @Override
    public String toString() { return "VoxelBlock{" + name + ", solid=" + solid + '}'; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VoxelBlock)) return false;
        VoxelBlock that = (VoxelBlock) o;
        return solid == that.solid && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, solid);
    }

    // Factory helpers
    /**
     * Cria um bloco de ar.
     *
     * @return bloco "air", não sólido
     */
    public static VoxelBlock air() { return new VoxelBlock("air", false); }

    /**
     * Cria um bloco sólido genérico.
     *
     * @return bloco "solid", sólido
     */
    public static VoxelBlock solid() { return new VoxelBlock("solid", true); }
}

