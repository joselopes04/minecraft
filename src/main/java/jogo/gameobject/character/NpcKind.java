package jogo.gameobject.character;

/**
 * Tipos de NPC que podem ser guardados no save (padrão Factory).
 * O save guarda o nome da constante (ex. "ZOMBIE"), que não muda se a classe mudar de nome ou de pacote.
 */
public enum NpcKind {
    /** Cão ({@link Dog}). */
    DOG,
    /** Villager ({@link Villager}). */
    VILLAGER,
    /** Zombie adulto ({@link Zombie}). */
    ZOMBIE,
    /** Zombie bebé ({@link BabyZombie}). */
    BABY_ZOMBIE,
    /** Zombie villager ({@link ZombieVillager}). */
    ZOMBIE_VILLAGER;

    /**
     * Cria um NPC novo deste tipo (padrão Factory), sem reflexão: só se instanciam classes conhecidas.
     *
     * @return uma instância nova da classe correspondente a esta constante
     */
    public Npc create() {
        return switch (this) {
            case DOG             -> new Dog();
            case VILLAGER        -> new Villager();
            case ZOMBIE          -> new Zombie();
            case BABY_ZOMBIE     -> new BabyZombie();
            case ZOMBIE_VILLAGER -> new ZombieVillager();
        };
    }

    /**
     * Converte o tipo lido do save. Aceita o formato atual ("ZOMBIE") e o dos saves anteriores,
     * que guardavam o nome completo da classe ("jogo.gameobject.character.Zombie").
     *
     * @param type o tipo guardado em {@code NpcSave.type}
     * @return o tipo correspondente, ou null se for desconhecido
     */
    public static NpcKind fromSaved(String type) {
        if (type == null) return null;
        try {
            return valueOf(type);
        } catch (IllegalArgumentException e) {
            // save antigo: nome completo da classe, só se aceitam as classes do jogo
            return switch (type) {
                case "jogo.gameobject.character.Dog"            -> DOG;
                case "jogo.gameobject.character.Villager"       -> VILLAGER;
                case "jogo.gameobject.character.Zombie"         -> ZOMBIE;
                case "jogo.gameobject.character.BabyZombie"     -> BABY_ZOMBIE;
                case "jogo.gameobject.character.ZombieVillager" -> ZOMBIE_VILLAGER;
                default -> null;
            };
        }
    }
}
