package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.renderer.ViewPort;
import jogo.config.WorldConfig;
import jogo.voxel.BlockLighting;

import static jogo.config.WorldConfig.DayNight.*;   // SKY_DAY_R, SKY_DAY_G, SKY_DAY_B

/**
 * Ciclo de dia e noite: controla a luminosidade (céu, blocos e modelos) e a dificuldade
 * (o intervalo entre spawns diminui a cada dia).
 */
public class DayNightAppState extends BaseAppState {

    private ViewPort viewPort;
    private float secondsElapsed = 0f; // segundos dentro do ciclo atual
    private int day = 1;
    private boolean night = false;
    private float brightness = 1f;
    private float lastApplied = -1f;

    /** Cria o ciclo a começar ao meio dia do dia 1. */
    public DayNightAppState() {}

    // Incializa o ciclo dia e noite
    @Override
    protected void initialize(Application app) {
        viewPort = app.getViewPort();
        applyLighting(true);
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
            if (!night) { 
                day++;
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
                    new ColorRGBA(SKY_DAY_R * brightness, SKY_DAY_G * brightness, SKY_DAY_B * brightness, 1f));
        }
        RenderAppState render = getState(RenderAppState.class);
        if (render != null)
            render.setBrightness(brightness);
        WorldAppState world = getState(WorldAppState.class);
        if (world != null)
            world.setBrightness(brightness);
    }

    /**
     * Intervalo entre spawns de inimigos: diminui a cada dia, até um mínimo.
     *
     * @return segundos entre spawns
     */
    public float getSpawnInterval() {
        float interval =  WorldConfig.Spawning.INTERVAL * (float) Math.pow(WorldConfig.Spawning.DIFFICULTY_FACTOR, day - 1);
        return Math.max(WorldConfig.Spawning.MIN_INTERVAL, interval);
    }

    /** Reinicia o ciclo de dia e noite ao meio dia do dia 1. */
    public void reset() {
        secondsElapsed = 0f;
        day = 1;
        night = false;
        brightness = 1f;
        applyLighting(true);
    }

    /**
     * Devolve o dia atual.
     *
     * @return número do dia (começa em 1)
     */
    public int getDay() {
        return day;
    }

    /**
     * Devolve o momento do ciclo atual.
     *
     * @return segundos desde o início do ciclo de hoje
     */
    public float getTime() {
        return secondsElapsed;
    }

    /**
     * Repõe o dia e o momento do ciclo vindos do save (dia inválido, 0 ou menos → dia 1).
     *
     * @param savedDay dia guardado
     * @param savedTime segundos dentro do ciclo guardados
     */
    public void restore(int savedDay, float savedTime) {
        day = Math.max(1, savedDay);
        secondsElapsed = savedTime;
    }

    /**
     * Diz se é noite (luminosidade abaixo do limiar).
     *
     * @return true se for noite
     */
    public boolean isNight() {
        return night;
    }

    /**
     * Devolve a luminosidade atual.
     *
     * @return valor entre a luminosidade mínima e 1
     */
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
