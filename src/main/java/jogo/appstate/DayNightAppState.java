package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.renderer.ViewPort;
import jogo.WorldConfig;
import jogo.voxel.BlockLighting;

// Ciclo de dia e noite: controla a luminosidade e a dificuldade 
public class DayNightAppState extends BaseAppState {

    private static final ColorRGBA SKY_DAY = new ColorRGBA(0.6f, 0.75f, 1f, 1f); // Cor do céu

    private ViewPort viewPort;
    private float secondsElapsed = 0f; // segundos dentro do ciclo atual
    private int day = 1;
    private boolean night = false;
    private float brightness = 1f;
    private float lastApplied = -1f;

    // Incializa o ciclo dia e noite
    @Override
    protected void initialize(Application app) {
        viewPort = app.getViewPort();
        applyLighting(true);
        System.out.println("[Dia/Noite] Dia " + day + " - Dia");
    }

    // Atualiza o ciclo de dia e noite
    @Override
    public void update(float tpf) {
        secondsElapsed = (secondsElapsed + tpf) % WorldConfig.DayNight.CYCLE_SECONDS; // Calcula o tempo decorrido

        // cycleProgress: 0 = meio-dia, 0.25 = pôr do sol, 0.5 = meia-noite, 0.75 = nascer do sol, 1 = meio-dia
        float cycleProgress = secondsElapsed / WorldConfig.DayNight.CYCLE_SECONDS; // Progresso do ciclo (0 a 1)
        float light = 0.5f + 0.5f * FastMath.cos(FastMath.TWO_PI * cycleProgress); // Calcula a luminosidade com base no ciclo (0 a 1)
        brightness = WorldConfig.DayNight.MIN_BRIGHTNESS + (1f - WorldConfig.DayNight.MIN_BRIGHTNESS) * light; // Calcula a luminosidade atual

        boolean nowNight = brightness < WorldConfig.DayNight.NIGHT_THRESHOLD;
        if (nowNight != night) {
            night = nowNight; // Atualiza o estado de dia/noite
            if (night) { 
                System.out.println("[Dia/Noite] Dia " + day + " - Anoiteceu (intervalo de spawn: "
                        + fmt(getSpawnInterval()) + "s)");
            } else {
                day++; 
                System.out.println("[Dia/Noite] Dia " + day + " - Amanheceu");
            }
        }
        applyLighting(false);
    }

    // Aplica a luminosidade ao terreno, céu, NPCs e luzes do mundo
    private void applyLighting(boolean force) {
        if (!force && Math.abs(brightness - lastApplied) < 0.005f)
            return;
        lastApplied = brightness;

        BlockLighting.setBrightness(brightness);
        if (viewPort != null) {
            viewPort.setBackgroundColor(
                    new ColorRGBA(SKY_DAY.r * brightness, SKY_DAY.g * brightness, SKY_DAY.b * brightness, 1f));
        }
        RenderAppState render = getState(RenderAppState.class);
        if (render != null)
            render.setBrightness(brightness);
        WorldAppState world = getState(WorldAppState.class);
        if (world != null)
            world.setBrightness(brightness);
    }

    // Intervalo entre spawns: menor à noite e diminui a cada dia
    public float getSpawnInterval() {
        float interval =  WorldConfig.Spawning.INTERVAL * (float) Math.pow(WorldConfig.Spawning.DIFFICULTY_FACTOR, day - 1);
        return Math.max(WorldConfig.Spawning.MIN_INTERVAL, interval);
    }

    // Reinicia o ciclo de dia e noite ao meio dia do dia 1
    public void reset() {
        secondsElapsed = 0f;
        day = 1;
        night = false;
        brightness = 1f;
        applyLighting(true);
        System.out.println("[Dia/Noite] Reiniciado - Dia 1");
    }


    private static String fmt(float v) {
        return String.format("%.1f", v);
    }

    public int getDay() {
        return day;
    }

    public boolean isNight() {
        return night;
    }

    public float getBrightness() {
        return brightness;
    }

    @Override
    protected void cleanup(Application app) {
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}
