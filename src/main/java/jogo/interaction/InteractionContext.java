package jogo.interaction;

import jogo.gameobject.character.Player;
import jogo.voxel.VoxelWorld;

/**
 * Contexto imutável fornecido a um objeto interagível no momento da ação.
 * Agrega o mundo voxel (world), a posição do bloco (logo) após a interação (pos)
 * e o jogador que a efetuou (player).
 *
 * @param world o mundo voxel
 * @param pos posição do bloco alvo (pode ser null se o alvo não for um bloco)
 * @param player o jogador que interagiu
 */
public record InteractionContext(VoxelWorld world, BlockPos pos, Player player) {}
