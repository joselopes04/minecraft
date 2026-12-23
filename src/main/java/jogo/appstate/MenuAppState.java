package jogo.appstate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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

import jogo.save.Leaderboard;
import jogo.save.SaveException;
import jogo.save.SaveGame;
import jogo.save.ScoreEntry;

/** Menu inicial: teclas 1 a 5 escolhem o mundo; D e depois um número apaga esse mundo. */
public class MenuAppState extends BaseAppState implements ActionListener {

    private static final int WORLD_SLOTS = 5;

    // Medidas do painel cinzento
    private static final float PADDING_X = 40f;
    private static final float PADDING_Y = 28f;
    private static final float GAP = 16f;
    private static final float LINE_THICKNESS = 2f;
    private static final float SCORE_LINE_FACTOR = 1.3f; // altura de linha da leaderboard (× tamanho da letra)
    private final BiConsumer<Integer, SaveGame> onChosen; // (slot, save ou null se for novo)

    private BitmapFont font;
    private Node menuNode;
    private int chosen = 0;
    private boolean deleteMode = false; // true depois de carregar D

    /**
     * Cria o menu de escolha do mundo.
     *
     * @param onChosen chamado com o número do mundo escolhido e o seu save (ou null se for um mundo novo)
     */
    public MenuAppState(BiConsumer<Integer, SaveGame> onChosen) {
        this.onChosen = onChosen;
    }

    @Override
    protected void initialize(Application app) {
        font = app.getAssetManager().loadFont("Interface/Fonts/Default.fnt");
        menuNode = new Node("MenuUI");
        ((SimpleApplication) app).getGuiNode().attachChild(menuNode);
        showText("");

        for (int i = 1; i <= WORLD_SLOTS; i++) {
            app.getInputManager().addMapping("Menu" + i, new KeyTrigger(KeyInput.KEY_1 + i - 1));
            app.getInputManager().addListener(this, "Menu" + i);
        }
        app.getInputManager().addMapping("MenuDelete", new KeyTrigger(KeyInput.KEY_D));
        app.getInputManager().addListener(this, "MenuDelete");
    }

    /** Constrói e centra o painel cinzento, as linhas de separação e o texto branco. */
    private void showText(String msg) {
        menuNode.detachAllChildren();

        float textSize = font.getCharSet().getRenderedSize() * 1.4f;
        float lineHeight = textSize * 1.35f;
        String header = deleteMode
                ? "APAGAR: carrega no número do mundo a apagar (D para cancelar)"
                : "Escolhe um mundo (tecla 1-" + WORLD_SLOTS + "), D para apagar:";
        String footer = "F5 no jogo para guardar. O Mundo é guardado ao sair.";
        boolean hasMsg = msg != null && !msg.isEmpty();

        List<String> scoreRows = leaderboardRows();

        // 1. Fundo cinzento apenas na zona do texto
        float panelW = Math.max(maxTextWidth(textSize, header, footer, hasMsg ? msg : "") + PADDING_X * 2f, 520f);
        float panelH = menuContentHeight(lineHeight, scoreRows.size(), scoreTextSize() * SCORE_LINE_FACTOR, hasMsg)
                + PADDING_Y * 2f;
        float panelX = (getApplication().getCamera().getWidth() - panelW) / 2f;
        float panelY = (getApplication().getCamera().getHeight() - panelH) / 2f;
        attachBackground(panelX, panelY, panelW, panelH);

        // Material e medidas das linhas horizontais de separação
        Material lineMat = unshadedMaterial(new ColorRGBA(0.75f, 0.75f, 0.80f, 0.85f));
        float lineW = panelW - PADDING_X * 1.4f;
        float lineX = panelX + (panelW - lineW) / 2f;

        // 2. Cabeçalho e 3. linha de separação superior
        float cursorY = panelY + panelH - PADDING_Y;
        attachCenteredText(header, textSize, ColorRGBA.White, panelX, panelW, cursorY);
        cursorY -= lineHeight + GAP;
        attachSeparator(lineX, cursorY - LINE_THICKNESS, lineW, LINE_THICKNESS, lineMat);
        cursorY -= LINE_THICKNESS + GAP;

        // 4. Lista de mundos e 5. linha de separação inferior
        cursorY = attachWorldList(textSize, lineHeight, panelX, panelW, cursorY) - GAP;
        attachSeparator(lineX, cursorY - LINE_THICKNESS, lineW, LINE_THICKNESS, lineMat);
        cursorY -= LINE_THICKNESS + GAP;

        // 6. Leaderboard: melhor pontuação primeiro
        cursorY = attachLeaderboard(scoreRows, textSize, lineHeight, panelX, panelW, cursorY) - GAP;

        // 7. Rodapé e 8. mensagem de estado/erro (se existir)
        attachCenteredText(footer, textSize, ColorRGBA.White, panelX, panelW, cursorY);
        if (hasMsg) {
            cursorY -= lineHeight + GAP * 0.5f;
            attachCenteredText(msg, textSize, ColorRGBA.Yellow, panelX, panelW, cursorY);
        }
    }

    /** Altura do conteúdo do painel (sem as margens). */
    private static float menuContentHeight(float lineHeight, int scoreRows, float scoreLineHeight, boolean hasMsg) {
        return lineHeight                                   // cabeçalho
                + GAP + LINE_THICKNESS + GAP                // separador 1
                + (WORLD_SLOTS * lineHeight)                      // lista de mundos
                + GAP + LINE_THICKNESS + GAP                // separador 2
                + lineHeight                                // título da leaderboard
                + scoreRows * scoreLineHeight + GAP         // pontuações
                + lineHeight                                // rodapé
                + (hasMsg ? (GAP * 0.5f + lineHeight) : 0); // mensagem extra opcional
    }

    /** Largura da linha de texto mais comprida (define a largura do painel). */
    private float maxTextWidth(float textSize, String... lines) {
        float max = 0f;
        for (String line : lines) {
            max = Math.max(max, createText(line, textSize, ColorRGBA.White).getLineWidth());
        }
        return max;
    }

    /** Uma linha por mundo, a dizer se já está guardado. @return o y da linha seguinte */
    private float attachWorldList(float textSize, float lineHeight, float panelX, float panelW, float cursorY) {
        for (int i = 1; i <= WORLD_SLOTS; i++) {
            String row = i + " - Mundo " + i + (SaveGame.exists(i) ? "   (guardado)" : "   (novo)");
            attachCenteredText(row, textSize, ColorRGBA.White, panelX, panelW, cursorY);
            cursorY -= lineHeight;
        }
        return cursorY;
    }

    private void attachBackground(float x, float y, float w, float h) {
        Geometry bgGeom = new Geometry("MenuBG", new Quad(w, h));
        bgGeom.setMaterial(unshadedMaterial(new ColorRGBA(0.25f, 0.25f, 0.28f, 0.90f)));
        bgGeom.setLocalTranslation(x, y, 0);
        menuNode.attachChild(bgGeom);
    }

    /** Linhas da leaderboard comum aos mundos, da melhor para a pior (relida sempre que o painel é desenhado). */
    private static List<String> leaderboardRows() {
        List<String> rows = new ArrayList<>();
        List<ScoreEntry> ranking;
        try {
            ranking = Leaderboard.load().ranking();
        } catch (IOException e) {
            System.err.println("Erro ao ler a leaderboard: " + e.getMessage());
            rows.add("Resultados ilegíveis (" + Leaderboard.DEFAULT_PATH + ")");
            return rows;
        }
        for (int i = 0; i < ranking.size(); i++) {
            ScoreEntry e = ranking.get(i);
            rows.add((i + 1) + ". " + e.kills() + " zombies  (Dia " + e.day() + ", Mundo " + e.world() + ")");
        }
        if (rows.isEmpty()) rows.add("Ainda sem resultados");
        return rows;
    }

    /** Título e linhas da leaderboard, com letra mais pequena. @return o y da linha seguinte */
    private float attachLeaderboard(List<String> rows, float textSize, float lineHeight,
                                    float panelX, float panelW, float cursorY) {
        // A fonte Default.fnt do jME não desenha ã, ç nem õ (ficam em branco): textos do ecrã sem essas letras
        attachCenteredText("Melhores resultados", textSize, ColorRGBA.Yellow, panelX, panelW, cursorY);
        cursorY -= lineHeight;
        float scoreSize = scoreTextSize();
        for (String row : rows) {
            attachCenteredText(row, scoreSize, ColorRGBA.White, panelX, panelW, cursorY);
            cursorY -= scoreSize * SCORE_LINE_FACTOR;
        }
        return cursorY;
    }

    private float scoreTextSize() {
        return font.getCharSet().getRenderedSize();
    }

    /** Material Unshaded de cor sólida com transparência. */
    private Material unshadedMaterial(ColorRGBA color) {
        Material mat = new Material(getApplication().getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", color);
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        return mat;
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
        } catch (SaveException e) {
            showText("Erro ao abrir o mundo " + slot + ": " + e.getMessage());
        } catch (IOException e) {
            showText("Erro ao carregar o mundo " + slot + ": " + e.getMessage());
        }
    }

    @Override
    protected void cleanup(Application app) {
        app.getInputManager().removeListener(this);
        for (int i = 1; i <= WORLD_SLOTS; i++) app.getInputManager().deleteMapping("Menu" + i);
        app.getInputManager().deleteMapping("MenuDelete");
        if (menuNode != null) {
            menuNode.removeFromParent();
            menuNode = null;
        }
    }

    @Override protected void onEnable() { }
    @Override protected void onDisable() { }
}
