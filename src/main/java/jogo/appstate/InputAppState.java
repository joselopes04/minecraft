package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;

/**
 * Lê o teclado e o rato e guarda o que o jogador pediu (andar, saltar, partir, colocar, ...).
 * Os outros AppStates leem os pedidos com os métodos consume*, que os limpam depois de lidos,
 * para cada clique ou tecla contar só uma vez.
 */
public class InputAppState extends BaseAppState implements ActionListener, AnalogListener {

    private boolean forward, backward, left, right;
    private boolean sprint;
    private volatile boolean jumpRequested;
    private volatile boolean jumpHeld; //Guarda se a tecla de salto está a ser carregada, para permitir o buffer do salto
    private volatile boolean breakRequested;
    private volatile boolean placeRequested;
    private volatile boolean uiLeftClickRequested;
    private volatile boolean uiRightClickRequested;
    private volatile boolean toggleShadingRequested;
    private volatile boolean respawnRequested;
    private volatile boolean interactRequested;
    private volatile boolean saveRequested;
    private volatile boolean dropRequested;
    private volatile int requestedHotbarSlot = -1;
    private volatile int hotbarScrollDelta = 0;
    private float mouseDX, mouseDY;
    private boolean mouseCaptured = true;

    /** Cria o AppState sem pedidos pendentes e com o rato capturado. */
    public InputAppState() {}

    @Override
    protected void initialize(Application app) {
        var im = app.getInputManager();
        // Movement keys
        im.addMapping("MoveForward", new KeyTrigger(KeyInput.KEY_W));
        im.addMapping("MoveBackward", new KeyTrigger(KeyInput.KEY_S));
        im.addMapping("MoveLeft", new KeyTrigger(KeyInput.KEY_A));
        im.addMapping("MoveRight", new KeyTrigger(KeyInput.KEY_D));
        im.addMapping("Jump", new KeyTrigger(KeyInput.KEY_SPACE));
        im.addMapping("Sprint", new KeyTrigger(KeyInput.KEY_LSHIFT));
        // Mouse look
        im.addMapping("MouseX+", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        im.addMapping("MouseX-", new MouseAxisTrigger(MouseInput.AXIS_X, true));
        im.addMapping("MouseY+", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        im.addMapping("MouseY-", new MouseAxisTrigger(MouseInput.AXIS_Y, true));
        // Toggle capture (use TAB, ESC exits app by default)
        im.addMapping("ToggleMouse", new KeyTrigger(KeyInput.KEY_TAB));
        // Break voxel (left mouse) / Place block (right mouse)
        im.addMapping("Break", new MouseButtonTrigger(com.jme3.input.MouseInput.BUTTON_LEFT));
        im.addMapping("Place", new MouseButtonTrigger(com.jme3.input.MouseInput.BUTTON_RIGHT));
        // Toggle shading (L)
        im.addMapping("ToggleShading", new KeyTrigger(KeyInput.KEY_L));
        // Respawn (R)
        im.addMapping("Respawn", new KeyTrigger(KeyInput.KEY_R));
        // Interact (E)
        im.addMapping("Interact", new KeyTrigger(KeyInput.KEY_E));
        // Guardar mundo (F5)
        im.addMapping("SaveWorld", new KeyTrigger(KeyInput.KEY_F5));
        // Largar item da hotbar (Q)
        im.addMapping("DropItem", new KeyTrigger(KeyInput.KEY_Q));
        // Hotbar slots (1-9) e scroll do rato
        im.addMapping("Hotbar1", new KeyTrigger(KeyInput.KEY_1));
        im.addMapping("Hotbar2", new KeyTrigger(KeyInput.KEY_2));
        im.addMapping("Hotbar3", new KeyTrigger(KeyInput.KEY_3));
        im.addMapping("Hotbar4", new KeyTrigger(KeyInput.KEY_4));
        im.addMapping("Hotbar5", new KeyTrigger(KeyInput.KEY_5));
        im.addMapping("Hotbar6", new KeyTrigger(KeyInput.KEY_6));
        im.addMapping("Hotbar7", new KeyTrigger(KeyInput.KEY_7));
        im.addMapping("Hotbar8", new KeyTrigger(KeyInput.KEY_8));
        im.addMapping("Hotbar9", new KeyTrigger(KeyInput.KEY_9));
        im.addMapping("HotbarScrollUp", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, false));
        im.addMapping("HotbarScrollDown", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, true));

        im.addListener(this, "MoveForward", "MoveBackward", "MoveLeft", "MoveRight", "Jump", "Sprint", "ToggleMouse", "Break", "Place", "ToggleShading", "Respawn", "Interact", "SaveWorld", "DropItem",
                "Hotbar1", "Hotbar2", "Hotbar3", "Hotbar4", "Hotbar5", "Hotbar6", "Hotbar7", "Hotbar8", "Hotbar9");
        im.addListener(this, "MouseX+", "MouseX-", "MouseY+", "MouseY-", "HotbarScrollUp", "HotbarScrollDown");
    }

    @Override
    protected void cleanup(Application app) {
        var im = app.getInputManager();
        im.deleteMapping("MoveForward");
        im.deleteMapping("MoveBackward");
        im.deleteMapping("MoveLeft");
        im.deleteMapping("MoveRight");
        im.deleteMapping("Jump");
        im.deleteMapping("Sprint");
        im.deleteMapping("MouseX+");
        im.deleteMapping("MouseX-");
        im.deleteMapping("MouseY+");
        im.deleteMapping("MouseY-");
        im.deleteMapping("ToggleMouse");
        im.deleteMapping("Break");
        im.deleteMapping("Place");
        im.deleteMapping("ToggleShading");
        im.deleteMapping("Respawn");
        im.deleteMapping("Interact");
        im.deleteMapping("SaveWorld");
        im.deleteMapping("DropItem");
        for (int i = 1; i <= 9; i++) {
            im.deleteMapping("Hotbar" + i);
        }
        im.deleteMapping("HotbarScrollUp");
        im.deleteMapping("HotbarScrollDown");
        im.removeListener(this);
    }

    @Override
    protected void onEnable() {
        setMouseCaptured(true);
    }

    @Override
    protected void onDisable() { }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        switch (name) {
            case "MoveForward" -> forward = isPressed;
            case "MoveBackward" -> backward = isPressed;
            case "MoveLeft" -> left = isPressed;
            case "MoveRight" -> right = isPressed;
            case "Sprint" -> sprint = isPressed;
            case "Jump" -> {
                jumpHeld = isPressed; //Ativa salto se a tecla está a ser carregada
                if (isPressed) jumpRequested = true; //Ativa salto se a tecla é pressionada
            }
            case "ToggleMouse" -> {
                if (isPressed) setMouseCaptured(!mouseCaptured);
            }
            case "Break" -> {
                // Separa o clique esquerdo conforme o contexto:
                // com o rato capturado, parte blocos no mundo; com o cursor livre, interage com os slots da UI.
                if (isPressed) {
                    if (mouseCaptured) breakRequested = true;
                    else uiLeftClickRequested = true;
                }
            }
            case "Place" -> {
                // Separa o clique direito conforme o contexto:
                // com o rato capturado, coloca blocos no mundo; com o cursor livre, divide/deposita 1 item na UI.
                if (isPressed) {
                    if (mouseCaptured) placeRequested = true;
                    else uiRightClickRequested = true;
                }
            }
            case "ToggleShading" -> {
                if (isPressed) toggleShadingRequested = true;
            }
            case "Respawn" -> {
                if (isPressed) respawnRequested = true;
            }
            case "Interact" -> {
                // Permite acionar a interação mesmo se o cursor estiver livre (mouseCaptured == false),
                // possibilitando ao jogador pressionar 'E' para fechar janelas de inventário abertas.
                if (isPressed) interactRequested = true;
            }
            case "SaveWorld" -> {
                if (isPressed) saveRequested = true;
            }
            case "DropItem" -> {
                if (isPressed && mouseCaptured) dropRequested = true;
            }
            // Seleção direta dos 9 slots da hotbar (teclas 1-9) apenas durante o jogo ativo
            case "Hotbar1" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 0; }
            case "Hotbar2" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 1; }
            case "Hotbar3" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 2; }
            case "Hotbar4" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 3; }
            case "Hotbar5" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 4; }
            case "Hotbar6" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 5; }
            case "Hotbar7" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 6; }
            case "Hotbar8" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 7; }
            case "Hotbar9" -> { if (isPressed && mouseCaptured) requestedHotbarSlot = 8; }
        }
    }

    @Override
    public void onAnalog(String name, float value, float tpf) {
        if (!mouseCaptured) return;
        switch (name) {
            case "MouseX+" -> mouseDX += value;
            case "MouseX-" -> mouseDX -= value;
            case "MouseY+" -> mouseDY += value;
            case "MouseY-" -> mouseDY -= value;
            // Navegação sequencial na hotbar através da roda do rato
            case "HotbarScrollUp" -> hotbarScrollDelta -= 1;
            case "HotbarScrollDown" -> hotbarScrollDelta += 1;
        }
    }

    /**
     * Direção do movimento pedida pelas teclas WASD, relativa à câmara.
     *
     * @return x = direita/esquerda, z = trás/frente (frente é -z, como no jME); componentes entre -1 e 1
     */
    public Vector3f getMovementXZ() {
        float fb = (forward ? 1f : 0f) + (backward ? -1f : 0f);
        float lr = (right ? 1f : 0f) + (left ? -1f : 0f);
        return new Vector3f(lr, 0f, -fb); // -fb so forward maps to -Z in JME default
    }

    /**
     * Diz se a tecla de correr (Shift) está carregada.
     *
     * @return true se está a correr
     */
    public boolean isSprinting() {
        return sprint;
    }

    /**
     * Diz se a tecla de salto está a ser carregada (para o buffer do salto e para nadar).
     *
     * @return true se o espaço está carregado
     */
    public boolean isJumpHeld() {
        return jumpHeld;
    }

    /**
     * Consome o pedido de salto (espaço).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeJumpRequested() {
        boolean jr = jumpRequested;
        jumpRequested = false;
        return jr;
    }

    /**
     * Consome o pedido de partir bloco / atacar (botão esquerdo com rato capturado).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeBreakRequested() {
        boolean r = breakRequested;
        breakRequested = false;
        return r;
    }

    /**
     * Consome o pedido de colocação de bloco (botão direito com rato capturado).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumePlaceRequested() {
        boolean r = placeRequested;
        placeRequested = false;
        return r;
    }

    /**
     * Consome o clique esquerdo na interface (botão esquerdo com inventário aberto).
     *
     * @return true se houve um clique desde a última chamada
     */
    public boolean consumeUiLeftClickRequested() {
        boolean r = uiLeftClickRequested;
        uiLeftClickRequested = false;
        return r;
    }

    /**
     * Consome o clique direito na interface (botão direito com inventário aberto).
     *
     * @return true se houve um clique desde a última chamada
     */
    public boolean consumeUiRightClickRequested() {
        boolean r = uiRightClickRequested;
        uiRightClickRequested = false;
        return r;
    }

    /**
     * Consome o pedido de ligar/desligar o sombreamento (L).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeToggleShadingRequested() {
        boolean r = toggleShadingRequested;
        toggleShadingRequested = false;
        return r;
    }

    /**
     * Consome o pedido de renascer (R).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeRespawnRequested() {
        boolean r = respawnRequested;
        respawnRequested = false;
        return r;
    }

    /**
     * Consome o pedido de guardar o mundo (F5).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeSaveRequested() {
        boolean r = saveRequested;
        saveRequested = false;
        return r;
    }

    /**
     * Consome o pedido de largar o item selecionado (Q).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeDropRequested() {
        boolean r = dropRequested;
        dropRequested = false;
        return r;
    }

    /**
     * Consome o pedido de interagir (E).
     *
     * @return true se houve um pedido desde a última chamada
     */
    public boolean consumeInteractRequested() {
        boolean r = interactRequested;
        interactRequested = false;
        return r;
    }

    /**
     * Consome o slot da hotbar pedido pelas teclas 1-9.
     *
     * @return o índice do slot (0 a 8), ou -1 se não houver pedido
     */
    public int consumeRequestedHotbarSlot() {
        int slot = requestedHotbarSlot;
        requestedHotbarSlot = -1;
        return slot;
    }

    /**
     * Consome o deslocamento acumulado da roda do rato para navegação na hotbar.
     *
     * @return número de slots a avançar (positivo) ou recuar (negativo)
     */
    public int consumeHotbarScrollDelta() {
        int delta = hotbarScrollDelta;
        hotbarScrollDelta = 0;
        return delta;
    }

    /**
     * Consome o movimento do rato acumulado desde a última chamada.
     *
     * @return deslocamento (x, y) em unidades analógicas do rato
     */
    public Vector2f consumeMouseDelta() {
        Vector2f d = new Vector2f(mouseDX, mouseDY);
        mouseDX = 0f;
        mouseDY = 0f;
        return d;
    }

    /**
     * Captura o rato (cursor escondido, controla a câmara) ou liberta-o (cursor visível, para a interface).
     *
     * @param captured true para capturar
     */
    public void setMouseCaptured(boolean captured) {
        this.mouseCaptured = captured;
        var im = getApplication().getInputManager();
        im.setCursorVisible(!captured);
        // Clear accumulated deltas when switching state
        mouseDX = 0f;
        mouseDY = 0f;
    }

    /**
     * Diz se o rato está capturado.
     *
     * @return true se o rato controla a câmara; false se o cursor está visível
     */
    public boolean isMouseCaptured() {
        return mouseCaptured;
    }
}