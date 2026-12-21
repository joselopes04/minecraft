package jogo.appstate;

import java.io.IOException;
import java.util.function.BiConsumer;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;

import jogo.save.SaveGame;

/** Menu inicial: teclas 1 a 5 escolhem o mundo; D e depois um número apaga esse mundo. */
public class MenuAppState extends BaseAppState implements ActionListener {

    private static final int SLOTS = 5;
    private final BiConsumer<Integer, SaveGame> onChosen; // (slot, save ou null se for novo)

    private BitmapFont font;
    private Node menuNode;
    private int chosen = 0;
    private boolean deleteMode = false; // true depois de carregar D

    public MenuAppState(BiConsumer<Integer, SaveGame> onChosen) {
        this.onChosen = onChosen;
    }

    @Override
    protected void initialize(Application app) {
        font = app.getAssetManager().loadFont("Interface/Fonts/Default.fnt");
        menuNode = new Node("MenuUI");
        ((SimpleApplication) app).getGuiNode().attachChild(menuNode);
        showText("");

        for (int i = 1; i <= SLOTS; i++) {
            app.getInputManager().addMapping("Menu" + i, new KeyTrigger(KeyInput.KEY_1 + i - 1));
            app.getInputManager().addListener(this, "Menu" + i);
        }
        app.getInputManager().addMapping("MenuDelete", new KeyTrigger(KeyInput.KEY_D));
        app.getInputManager().addListener(this, "MenuDelete");
    }

    /** Constrói e centra o painel cinzento, as linhas de separação e o texto branco. */
    private void showText(String msg) {
        menuNode.detachAllChildren();

        float screenW = getApplication().getCamera().getWidth();
        float screenH = getApplication().getCamera().getHeight();
        float textSize = font.getCharSet().getRenderedSize() * 1.4f;
        float lineHeight = textSize * 1.35f;

        String header = deleteMode
                ? "APAGAR: carrega no nº do mundo a apagar (D para cancelar)"
                : "Escolhe um mundo (tecla 1-" + SLOTS + "), D para apagar:";

        String footer = "F5 no jogo para guardar. O Mundo é guardado ao sair.";
        boolean hasMsg = msg != null && !msg.isEmpty();

        // Dimensões do painel cinzento
        float paddingX = 40f;
        float paddingY = 28f;
        float gap = 16f;
        float lineThickness = 2f;

        float contentH = lineHeight                         // cabeçalho
                + gap + lineThickness + gap                 // separador 1
                + (SLOTS * lineHeight)                      // lista de mundos
                + gap + lineThickness + gap                 // separador 2
                + lineHeight                                // rodapé
                + (hasMsg ? (gap * 0.5f + lineHeight) : 0); // mensagem extra opcional

        float maxTextW = Math.max(
                createText(header, textSize, ColorRGBA.White).getLineWidth(),
                createText(footer, textSize, ColorRGBA.White).getLineWidth()
        );
        if (hasMsg) {
            maxTextW = Math.max(maxTextW, createText(msg, textSize, ColorRGBA.Yellow).getLineWidth());
        }

        float panelW = Math.max(maxTextW + paddingX * 2f, 520f);
        float panelH = contentH + paddingY * 2f;
        float panelX = (screenW - panelW) / 2f;
        float panelY = (screenH - panelH) / 2f;

        // 1. Fundo cinzento apenas na zona do texto
        Material bgMat = new Material(getApplication().getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        bgMat.setColor("Color", new ColorRGBA(0.25f, 0.25f, 0.28f, 0.90f));
        bgMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        Geometry bgGeom = new Geometry("MenuBG", new Quad(panelW, panelH));
        bgGeom.setMaterial(bgMat);
        bgGeom.setLocalTranslation(panelX, panelY, 0);
        menuNode.attachChild(bgGeom);

        // Material para as linhas horizontais de separação
        Material lineMat = new Material(getApplication().getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        lineMat.setColor("Color", new ColorRGBA(0.75f, 0.75f, 0.80f, 0.85f));
        lineMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);

        float lineW = panelW - paddingX * 1.4f;
        float lineX = panelX + (panelW - lineW) / 2f;

        // 2. Cabeçalho centrado
        float cursorY = panelY + panelH - paddingY;
        attachCenteredText(header, textSize, ColorRGBA.White, panelX, panelW, cursorY);
        cursorY -= lineHeight + gap;

        // 3. Linha de separação superior
        attachSeparator(lineX, cursorY - lineThickness, lineW, lineThickness, lineMat);
        cursorY -= lineThickness + gap;

        // 4. Lista de mundos centrada
        for (int i = 1; i <= SLOTS; i++) {
            String row = i + " - Mundo " + i + (SaveGame.exists(i) ? "   (guardado)" : "   (novo)");
            attachCenteredText(row, textSize, ColorRGBA.White, panelX, panelW, cursorY);
            cursorY -= lineHeight;
        }
        cursorY -= gap;

        // 5. Linha de separação inferior
        attachSeparator(lineX, cursorY - lineThickness, lineW, lineThickness, lineMat);
        cursorY -= lineThickness + gap;

        // 6. Rodapé centrado
        attachCenteredText(footer, textSize, ColorRGBA.White, panelX, panelW, cursorY);

        // 7. Mensagem de estado/erro (se existir)
        if (hasMsg) {
            cursorY -= lineHeight + gap * 0.5f;
            attachCenteredText(msg, textSize, ColorRGBA.Yellow, panelX, panelW, cursorY);
        }
    }

    private BitmapText createText(String content, float size, ColorRGBA color) {
        BitmapText bt = new BitmapText(font);
        bt.setSize(size);
        bt.setColor(color);
        bt.setText(content);
        return bt;
    }

    private void attachCenteredText(String content, float size, ColorRGBA color, float panelX, float panelW, float y) {
        BitmapText bt = createText(content, size, color);
        float x = panelX + (panelW - bt.getLineWidth()) / 2f;
        bt.setLocalTranslation(x, y, 1);
        menuNode.attachChild(bt);
    }

    private void attachSeparator(float x, float y, float width, float thickness, Material mat) {
        Geometry line = new Geometry("MenuSeparator", new Quad(width, thickness));
        line.setMaterial(mat);
        line.setLocalTranslation(x, y, 1);
        menuNode.attachChild(line);
    }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        if (!isPressed) return;
        if (name.equals("MenuDelete")) {
            deleteMode = !deleteMode;
            showText("");
        } else {
            chosen = Integer.parseInt(name.substring(4)); // "Menu3" -> 3
        }
    }

    @Override
    public void update(float tpf) {
        if (chosen == 0) return;
        int slot = chosen;
        chosen = 0;

        if (deleteMode) {
            deleteMode = false;
            try {
                SaveGame.delete(slot);
                showText("Mundo " + slot + " apagado.");
            } catch (IOException e) {
                showText("Erro ao apagar: " + e.getMessage());
            }
            return;
        }

        try {
            SaveGame save = SaveGame.exists(slot) ? SaveGame.load(slot) : null;
            getStateManager().detach(this);
            onChosen.accept(slot, save);
        } catch (IOException e) {
            showText("Erro ao carregar o mundo " + slot + ": " + e.getMessage());
        }
    }

    @Override
    protected void cleanup(Application app) {
        app.getInputManager().removeListener(this);
        for (int i = 1; i <= SLOTS; i++) app.getInputManager().deleteMapping("Menu" + i);
        app.getInputManager().deleteMapping("MenuDelete");
        if (menuNode != null) {
            menuNode.removeFromParent();
            menuNode = null;
        }
    }

    @Override protected void onEnable() { }
    @Override protected void onDisable() { }
}
