package jogo;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.jme3.app.SimpleApplication;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;

import jogo.appstate.DayNightAppState;
import jogo.appstate.HudAppState;
import jogo.appstate.InputAppState;
import jogo.appstate.InteractionAppState;
import jogo.appstate.MenuAppState;
import jogo.appstate.NpcAppState;
import jogo.appstate.PlayerAppState;
import jogo.appstate.RenderAppState;
import jogo.appstate.WorldAppState;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.gameobject.character.Player;
import jogo.save.SaveGame;

/**
 * Aplicação principal do jogo (jMonkeyEngine): arranca o motor e liga os AppStates.
 */
public class Jogo extends SimpleApplication {
  private static final Logger BULLET_LOGGER = Logger.getLogger("com.jme3.bullet"); // Suppress Bullet physics debug logs

    /** Cria a aplicação (a configuração é feita em main e em simpleInitApp). */
    public Jogo() {}

    /**
     * Ponto de entrada: configura a janela e arranca o jogo.
     *
     * @param args argumentos da linha de comandos (não usados)
     */
    public static void main(String[] args) {

        BULLET_LOGGER.setLevel(Level.WARNING); // Suppress Bullet physics debug logs

        // LWJGL's legacy memory backend uses deprecated sun.misc.Unsafe APIs.
        // FFM is available on Java 25+; preserve explicit user backend choices.
        if (Runtime.version().feature() >= 25
                && System.getProperty("org.lwjgl.system.memoryBackend") == null) {
            System.setProperty("org.lwjgl.system.memoryBackend", "ffm");
        }
        Jogo app = new Jogo();
        // AWT dialogs conflict with LWJGL first-thread startup on macOS.
        boolean isMac = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("mac");
        app.setShowSettings(!isMac);
        AppSettings settings = new AppSettings(true);
        settings.setTitle("IscteCraft");
        settings.setWidth(1280);
        settings.setHeight(720);
        settings.setGammaCorrection(false); // sem correção gama sRGB (as texturas foram pensadas para isto)
        settings.setVSync(false);
        app.setSettings(settings);
        app.start();
    }

    private BulletAppState bulletAppState;
    private WorldAppState world; // null enquanto estiver no menu

    @Override
    public void simpleInitApp() {
        // disable flyCam, we manage camera ourselves
        flyCam.setEnabled(false);
        setDisplayStatView(false); // esconde o painel de estatísticas do jME
        setDisplayFps(true);       // mostra a linha "Frames per second" do jME
        viewPort.setBackgroundColor(new ColorRGBA(0.6f, 0.75f, 1f, 1f)); // sky-like

        // Physics
        bulletAppState = new BulletAppState();
        stateManager.attach(bulletAppState);
        bulletAppState.setDebugEnabled(false); // toggle off later

        // Começa no menu; o jogo só arranca quando um mundo for escolhido
        stateManager.attach(new MenuAppState(this::startGame));
    }

    /** Arranca o jogo com o mundo escolhido no menu (save == null → mundo novo). */
    private void startGame(int slot, SaveGame save) {
        inputManager.setCursorVisible(false);
        PhysicsSpace physicsSpace = bulletAppState.getPhysicsSpace();

        // AppStates (order matters a bit: input -> world -> render -> interaction -> player)
        InputAppState input = new InputAppState();
        stateManager.attach(input);

        world = new WorldAppState(rootNode, assetManager, physicsSpace, cam, input, slot, save);
        stateManager.attach(world);

        // Engine registry and render layers
        GameRegistry registry = new GameRegistry();
        RenderIndex renderIndex = new RenderIndex();
        world.setRenderIndex(renderIndex);
        stateManager.attach(new RenderAppState(rootNode, assetManager, registry, renderIndex));
        DayNightAppState dayNight = new DayNightAppState(); // Ciclo dia e noite
        if (save != null) dayNight.restore(save.day(), save.dayTime()); // repõe o dia e a hora guardados
        stateManager.attach(dayNight);

        // Shared Player instance for decoupling and consistency across systems
        // A mesma instância da entidade lógica Player é partilhada entre os AppStates:
        // - PlayerAppState: atualiza posição, câmara e física do jogador
        // - InteractionAppState: acede e altera o estado do contentor aberto do jogador
        // - HudAppState: observa o contentor aberto para desenhar a interface e libertar o rato, de modo interagir com os itens lá presentes
        Player player = new Player();

        PlayerAppState playerAppState = new PlayerAppState(rootNode, assetManager, cam, input, physicsSpace, world, player);
        if (save != null) {
            // repõe o inventário guardado (substitui os itens iniciais)
            for (int i = 0; i < player.getHotbar().getSize(); i++) player.getHotbar().setItem(i, save.hotbar().getItem(i));
            for (int i = 0; i < player.getPersonalInventory().getSize(); i++) player.getPersonalInventory().setItem(i, save.inventory().getItem(i));
            player.setSelectedSlot(save.selectedSlot());
            if (save.health() > 0) player.setHealth(save.health()); // repõe a vida guardada (0 = save antigo, vida cheia)
            playerAppState.setLoadedState(new Vector3f(save.x(), save.y(), save.z()), save.yaw(), save.pitch());
        }
        stateManager.attach(playerAppState);
        NpcAppState npcAppState = new NpcAppState(registry, playerAppState, world);
        if (save != null) {
            npcAppState.getScores().setWorldTop(save.topKills() != null
                    ? save.topKills()
                    : List.of(save.bestZombieKills())); // save antigo: o recorde é a primeira pontuação
            npcAppState.getScores().setCurrentKills(save.zombieKills()); // repõe a contagem atual
            npcAppState.restoreNpcs(save.npcs()); // recria os NPCs (incluindo os aliados domesticados)
        }
        stateManager.attach(npcAppState);

        
        InteractionAppState interactionAppState = new InteractionAppState(rootNode, cam, input, renderIndex, world, player);
        stateManager.attach(interactionAppState);

        // HUD (crosshair and reactive container UI)
        stateManager.attach(new HudAppState(guiNode, assetManager, input, player));
    }

    /** Guarda automaticamente ao fechar o jogo (ESC ou fechar a janela). */
    @Override
    public void destroy() {
        if (world != null && world.isInitialized()) world.saveNow();
        super.destroy();
    }
}
