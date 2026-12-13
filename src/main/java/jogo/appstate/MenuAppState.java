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

import jogo.save.SaveGame;

/** Menu inicial: teclas 1 a 5 escolhem o mundo; D e depois um número apaga esse mundo. */
public class MenuAppState extends BaseAppState implements ActionListener {

    private static final int SLOTS = 5;
    private final BiConsumer<Integer, SaveGame> onChosen; // (slot, save ou null se for novo)
    private BitmapText text;
    private int chosen = 0;
    private boolean deleteMode = false; // true depois de carregar D

    public MenuAppState(BiConsumer<Integer, SaveGame> onChosen) {
        this.onChosen = onChosen;
    }

    @Override
    protected void initialize(Application app) {
        BitmapFont font = app.getAssetManager().loadFont("Interface/Fonts/Default.fnt");
        text = new BitmapText(font);
        text.setSize(font.getCharSet().getRenderedSize() * 1.5f);
        text.setLocalTranslation(100, app.getCamera().getHeight() - 100, 0);
        ((SimpleApplication) app).getGuiNode().attachChild(text);
        showText("");

        for (int i = 1; i <= SLOTS; i++) {
            app.getInputManager().addMapping("Menu" + i, new KeyTrigger(KeyInput.KEY_1 + i - 1));
            app.getInputManager().addListener(this, "Menu" + i);
        }
        app.getInputManager().addMapping("MenuDelete", new KeyTrigger(KeyInput.KEY_D));
        app.getInputManager().addListener(this, "MenuDelete");
    }

    private void showText(String msg) {
        StringBuilder sb = new StringBuilder(deleteMode
                ? "APAGAR: carrega o numero do mundo a apagar (D para cancelar)\n\n"
                : "Escolhe um mundo (tecla 1-" + SLOTS + "), D para apagar:\n\n");
        for (int i = 1; i <= SLOTS; i++) {
            sb.append(i).append(" - Mundo ").append(i)
              .append(SaveGame.exists(i) ? "   (guardado)" : "   (novo)").append("\n");
        }
        sb.append("\nF5 no jogo para guardar. Tambem guarda ao sair.\n").append(msg);
        text.setText(sb.toString());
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
        text.removeFromParent();
    }

    @Override protected void onEnable() { }
    @Override protected void onDisable() { }
}
