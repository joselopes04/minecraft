package jogo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;

import jogo.appstate.DayNightAppState;
import jogo.appstate.MenuAppState;
import jogo.appstate.NpcAppState;
import jogo.appstate.PlayerAppState;
import jogo.appstate.WorldAppState;
import jogo.config.TerrainConfig;
import jogo.config.WorldConfig;
import jogo.gameobject.character.*;
import jogo.gameobject.item.*;
import jogo.interaction.BlockPos;
import jogo.inventory.Container;
import jogo.voxel.*;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.terrain.Biome;
import jogo.voxel.terrain.TerrainGenerator;

/** Ferramenta externa (não faz parte do projeto) para tirar capturas para o handbook. */
public class CaptureJogo extends Jogo {

    static String OUT;
    static String ONLY; // prefixo opcional: só corre os passos cujo nome começa assim

    public static void main(String[] args) {
        OUT = args[0];
        ONLY = args.length > 1 ? args[1] : null;
        if (Runtime.version().feature() >= 25) System.setProperty("org.lwjgl.system.memoryBackend", "ffm");
        CaptureJogo app = new CaptureJogo();
        app.setShowSettings(false);
        AppSettings s = new AppSettings(true);
        s.setTitle("Isctecraft capture");
        s.setWidth(1600);
        s.setHeight(900);
        s.setGammaCorrection(false);
        s.setVSync(true);
        s.setSamples(4);
        app.setSettings(s);
        app.setPauseOnLostFocus(false);
        app.start();
    }

    ScreenshotAppState shots;

    @Override
    public void simpleInitApp() {
        super.simpleInitApp();
        setDisplayFps(false);
        shots = new ScreenshotAppState(OUT + "/", "shot");
        shots.setIsNumbered(false);
        stateManager.attach(shots);
        stateManager.attach(new Director());
    }

    @Override
    public void destroy() {
        try { Field f = Jogo.class.getDeclaredField("world"); f.setAccessible(true); f.set(this, null); } catch (Exception e) { }
        super.destroy();
    }

    static Object get(Object o, Class<?> c, String name) {
        try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (Exception e) { throw new RuntimeException(e); }
    }
    static void set(Object o, Class<?> c, String name, Object v) {
        try { Field f = c.getDeclaredField(name); f.setAccessible(true); f.set(o, v); } catch (Exception e) { throw new RuntimeException(e); }
    }

    record Step(String name, float delay, Runnable action) { }

    class Director extends BaseAppState {
        final List<Step> steps = new ArrayList<>();
        int idx = 0;
        float timer = 2.5f;
        boolean pendingShot = false;
        String pendingName;
        Float pinnedTime = 0f; // segundos do ciclo dia/noite fixos (0 = meio-dia)
        Vector3f camPos; float camYaw, camPitch; // câmara manual (null = do jogador)
        TerrainGenerator gen = new TerrainGenerator(WorldConfig.World.SEED);
        Map<Biome, int[]> biomeSpots = new EnumMap<>(Biome.class);
        List<Npc> spawned = new ArrayList<>();

        @Override protected void initialize(Application app) { findBiomes(); buildSteps(); }
        @Override protected void cleanup(Application app) { }
        @Override protected void onEnable() { }
        @Override protected void onDisable() { }

        PlayerAppState pas() { return stateManager.getState(PlayerAppState.class); }
        WorldAppState world() { return stateManager.getState(WorldAppState.class); }
        NpcAppState npcs() { return stateManager.getState(NpcAppState.class); }
        Player player() { return pas().getPlayer(); }

        int h(int x, int z) { return gen.generateTerrainHeight(x, z); }

        void findBiomes() {
            for (int r = 0; r < 9000 && biomeSpots.size() < Biome.values().length; r += 48) {
                for (int a = 0; a < 360; a += (r == 0 ? 360 : Math.max(3, 2000 / Math.max(r, 1)))) {
                    int x = (int) (r * Math.cos(Math.toRadians(a)));
                    int z = (int) (r * Math.sin(Math.toRadians(a)));
                    Biome b = gen.getBiome(x, z);
                    if (biomeSpots.containsKey(b)) continue;
                    boolean pure = true;
                    int bad = 0; for (int dx = -40; dx <= 40; dx += 10)
                        for (int dz = -40; dz <= 40; dz += 10) {
                            if (gen.getBiome(x + dx, z + dz) != b) bad++;
                            int hh = h(x + dx, z + dz);
                            if (b != Biome.SWAMP && hh < TerrainConfig.Relief.SEA_LEVEL + 1) bad++;
                        }
                    pure = bad <= (r > 4000 ? 25 : 8); if (pure && gen.getLavaLake(x, z) == null) {
                        biomeSpots.put(b, new int[] { x, z });
                        System.out.println("[cap] " + b + " at " + x + "," + z + " h=" + h(x, z));
                    }
                }
            }
        }

        void cam(int x, int z, float up, float yaw, float pitch) {
            camPos = new Vector3f(x + 0.5f, h(x, z) + up, z + 0.5f);
            camYaw = yaw; camPitch = pitch;
        }

        void hud(boolean show) { guiNode.setCullHint(show ? Spatial.CullHint.Inherit : Spatial.CullHint.Always); }

        void warpPlayer(float x, float y, float z, float yaw, float pitch) {
            PlayerAppState p = pas();
            Object cc = get(p, PlayerAppState.class, "characterControl");
            try {
                Method warp = cc.getClass().getMethod("warp", Vector3f.class);
                warp.invoke(cc, new Vector3f(x, y, z));
            } catch (Exception e) { throw new RuntimeException(e); }
            set(p, PlayerAppState.class, "yaw", yaw);
            set(p, PlayerAppState.class, "pitch", pitch);
        }

        void clearNpcs() {
            List<?> list = (List<?>) get(npcs(), NpcAppState.class, "npcs");
            jogo.engine.GameRegistry reg = (jogo.engine.GameRegistry) get(npcs(), NpcAppState.class, "registry");
            for (Object o : new ArrayList<>(list)) reg.remove((Npc) o);
            list.clear();
        }

        Npc spawn(Npc n, float x, float z, float faceX, float faceZ) {
            int top = world().getVoxelWorld().getTopSolidY((int) Math.floor(x), (int) Math.floor(z));
            n.setPosition(x, top + 1f, z);
            float heading = FastMath.atan2(faceX - x, faceZ - z);
            set(n, Npc.class, "heading", heading);
            npcs().addNpc(n);
            return n;
        }

        void add(String name, float wait, Runnable r) { steps.add(new Step(name, wait, r)); }
        void shot(String name) { add(name, 0.6f, () -> { pendingShot = true; pendingName = name; }); }

        /** Câmara fica num ponto e olha para (tx,tz) a partir de dist blocos, à altura up. */
        void lookAt(float tx, float tz, float dist, float angle, float up) {
            float cx = tx + FastMath.sin(angle) * dist, cz = tz + FastMath.cos(angle) * dist;
            float ty = world().getVoxelWorld().getTopSolidY((int) Math.floor(tx), (int) Math.floor(tz)) + 1.6f;
            float cy = Math.max(ty + up, world().getVoxelWorld().getTopSolidY((int) Math.floor(cx), (int) Math.floor(cz)) + 1.7f);
            camPos = new Vector3f(cx, cy, cz);
            Vector3f d = new Vector3f(tx - cx, ty - 0.6f - cy, tz - cz);
            camYaw = FastMath.atan2(-d.x, -d.z);
            camPitch = FastMath.atan2(d.y, FastMath.sqrt(d.x * d.x + d.z * d.z));
        }

        void buildSteps() {
            add("menu", 0.5f, () -> { hud(true); });
            shot("menu");
            add("start", 4f, () -> {
                stateManager.detach(stateManager.getState(MenuAppState.class));
                try {
                    Method m = Jogo.class.getDeclaredMethod("startGame", int.class, jogo.save.SaveGame.class);
                    m.setAccessible(true);
                    m.invoke(CaptureJogo.this, 4, null);
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            add("setup", 0.5f, () -> { npcs().setEnabled(false); pas().setEnabled(false); });

            // --- Biomas: vista panorâmica, sem HUD ---
            for (Biome b : Biome.values()) {
                int[] p = biomeSpots.get(b);
                if (p == null) continue;
                String n = "biome_" + b.name().toLowerCase();
                float up = b == Biome.MOUNTAINS ? 25f : 9f;
                for (int k = 0; k < 3; k++) {
                    final int kk = k;
                    add(n + "_go" + k, k == 0 ? 14f : 3f, () -> { hud(false); pinnedTime = 0f; cam(p[0], p[1], up, kk * FastMath.TWO_PI / 3f, -0.22f); });
                    shot(n + "_" + k);
                }
            }

            int[] pl = biomeSpots.getOrDefault(Biome.PLAINS, new int[] { 0, 0 });
            int px = pl[0], pz = pl[1];

            add("plains_load", 14f, () -> { hud(false); pinnedTime = 0f; cam(px, pz, 6f, 0f, -0.2f); });
            // --- Mobs individuais (de dia) ---
            String[] mobs = { "dog", "villager", "zombie", "babyzombie", "zombievillager" };
            for (String m : mobs) {
                add("mob_" + m + "_go", 1.5f, () -> {
                    hud(false); pinnedTime = 0f; clearNpcs();
                    Npc n = switch (m) {
                        case "dog" -> new Dog(); case "villager" -> new Villager(); case "zombie" -> new Zombie();
                        case "babyzombie" -> new BabyZombie(); default -> new ZombieVillager();
                    };
                    float ang = 0.6f;
                    float cx = px + 0.5f + FastMath.sin(ang) * 4f, cz = pz + 0.5f + FastMath.cos(ang) * 4f;
                    spawn(n, px + 0.5f, pz + 0.5f, cx, cz);
                    lookAt(px + 0.5f, pz + 0.5f, m.contains("baby") || m.equals("dog") ? 4.2f : 6f, ang, 0.1f);
                });
                shot("mob_" + m);
            }

            // --- Amigos juntos (dia) e zombies à noite ---
            add("friends_go", 1.5f, () -> {
                hud(false); pinnedTime = 0f; clearNpcs();
                float fx = px + 0.5f, fz = pz + 0.5f;
                float cx = fx + 7f, cz = fz + 7f;
                spawn(new Villager(), fx - 1.2f, fz + 0.8f, cx, cz);
                spawn(new Dog(), fx + 1.2f, fz - 0.8f, cx, cz);
                spawn(new Villager(), fx - 2.8f, fz - 2.5f, cx, cz);
                lookAt(fx, fz, 8f, FastMath.QUARTER_PI, 1.5f);
            });
            shot("group_friends");
            for (float t : new float[] { 0.36f, 0.40f, 0.44f }) {
                add("night_go_" + t, 1.5f, () -> {
                    hud(false); pinnedTime = t * WorldConfig.DayNight.CYCLE_SECONDS; clearNpcs();
                    float fx = px + 0.5f, fz = pz + 0.5f;
                    float cx = fx + 7f, cz = fz + 7f;
                    spawn(new Zombie(), fx - 1.5f, fz + 0.5f, cx, cz);
                    spawn(new BabyZombie(), fx + 1.5f, fz - 0.5f, cx, cz);
                    spawn(new ZombieVillager(), fx - 3f, fz - 3f, cx, cz);
                    spawn(new Zombie(), fx + 0.5f, fz - 4f, cx, cz);
                    lookAt(fx, fz, 8f, FastMath.QUARTER_PI, 1.5f);
                });
                shot("group_night_" + (int) (t * 100));
            }

            // --- Dia e noite: mesma vista a horas diferentes ---
            float[] times = { 0f, 0.27f, 0.5f, 0.75f };
            String[] tn = { "noon", "sunset", "midnight", "sunrise" };
            for (int i = 0; i < times.length; i++) {
                final float t = times[i];
                add("time_" + tn[i] + "_go", 1.5f, () -> { hud(false); clearNpcs(); pinnedTime = t * WorldConfig.DayNight.CYCLE_SECONDS; cam(px + 20, pz + 20, 7f, FastMath.QUARTER_PI, -0.15f); });
                shot("time_" + tn[i]);
            }

            // --- Jogo normal com HUD ---
            add("hud_go", 4f, () -> {
                clearNpcs(); pinnedTime = 0f; hud(true);
                Player p = player();
                Container hb = p.getHotbar();
                for (int i = 0; i < hb.getSize(); i++) hb.setItem(i, null);
                hb.setItem(0, new ToolItem(ToolMaterial.DIAMOND, ToolType.PICKAXE));
                hb.setItem(1, new ToolItem(ToolMaterial.IRON, ToolType.SWORD));
                hb.setItem(2, new ToolItem(ToolMaterial.STONE, ToolType.AXE));
                hb.setItem(3, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS, 32));
                hb.setItem(4, new FamilyItem<>(StoneType.STONE, StonePart.RAW, 48));
                hb.setItem(5, new CraftingTableItem(1));
                hb.setItem(6, new FurnaceItem(1));
                hb.setItem(7, new CoalItem(12));
                hb.setItem(8, new StickItem(16));
                p.setSelectedSlot(0);
                p.setHealth(70);
                int y = world().getVoxelWorld().getTopSolidY(px, pz) + 1;
                camPos = null;
                pas().setEnabled(true);
                warpPlayer(px + 0.5f, y + 0.2f, pz + 0.5f, FastMath.QUARTER_PI, -0.25f);
            });
            shot("hud_gameplay");
            add("hud_look_down", 1f, () -> set(pas(), PlayerAppState.class, "pitch", -0.7f));
            shot("hud_block_target");

            // --- Inventário ---
            add("inv_go", 1.5f, () -> {
                Player p = player();
                Container inv = p.getPersonalInventory();
                for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, null);
                inv.setItem(0, new FamilyItem<>(WoodType.OAK, WoodPart.LOG, 20));
                inv.setItem(1, new FamilyItem<>(WoodType.BIRCH, WoodPart.LOG, 9));
                inv.setItem(2, new DiamondItem(5));
                inv.setItem(3, new IronIngotItem(14));
                inv.setItem(4, new GoldIngotItem(6));
                inv.setItem(5, new EmeraldItem(3));
                inv.setItem(9, new FamilyItem<>(OreType.IRON, OrePart.ORE, 8));
                inv.setItem(10, new SandItem(30));
                inv.setItem(11, new DirtItem(64));
                inv.setItem(12, new BucketItem(BucketItem.Content.EMPTY));
                inv.setItem(Player.HELMET_SLOT, new ArmorItem(ArmorMaterial.IRON, ArmorType.HELMET));
                inv.setItem(Player.CHESTPLATE_SLOT, new ArmorItem(ArmorMaterial.IRON, ArmorType.CHESTPLATE));
                inv.setItem(Player.LEGGINGS_SLOT, new ArmorItem(ArmorMaterial.GOLD, ArmorType.LEGGINGS));
                inv.setItem(Player.BOOTS_SLOT, new ArmorItem(ArmorMaterial.DIAMOND, ArmorType.BOOTS));
                inv.setItem(Player.CRAFT_GRID_START, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS, 1));
                inv.setItem(Player.CRAFT_GRID_START + 2, new FamilyItem<>(WoodType.OAK, WoodPart.PLANKS, 1));
                inv.setItem(Player.CRAFT_RESULT_SLOT, new StickItem(4));
                p.openPersonalInventory();
            });
            shot("ui_inventory");
            add("craft_go", 1.5f, () -> {
                Player p = player(); p.closeContainer();
            });
            add("craft_open", 1.5f, () -> {
                Player p = player();
                Container c = world().getVoxelWorld().getOrCreateContainer(new BlockPos(px, -50, pz), CraftingTableBlockType.CONTAINER_TITLE, 10);
                c.setItem(0, new IronIngotItem(1)); c.setItem(1, new IronIngotItem(1)); c.setItem(2, new IronIngotItem(1));
                c.setItem(4, new StickItem(1)); c.setItem(7, new StickItem(1));
                c.setItem(CraftingTableBlockType.RESULT_SLOT, new ToolItem(ToolMaterial.IRON, ToolType.PICKAXE));
                p.openContainer(c);
            });
            shot("ui_crafting");
            add("furn_close", 1.5f, () -> player().closeContainer());
            add("furn_open", 3f, () -> {
                Player p = player();
                Container c = world().getVoxelWorld().getOrCreateContainer(new BlockPos(px, -51, pz), jogo.inventory.FurnaceContainer::new);
                c.setItem(0, new FamilyItem<>(OreType.IRON, OrePart.ORE, 8));
                c.setItem(1, new CoalItem(5));
                c.setItem(2, new IronIngotItem(4));
                p.openContainer(c);
            });
            shot("ui_furnace");
            add("furn_close2", 1f, () -> player().closeContainer());

            // --- Debaixo da terra: abre uma sala no meio da pedra ---
            add("cave_go", 3f, () -> {
                pas().setEnabled(false); hud(false); pinnedTime = 0f;
                VoxelWorld vw = world().getVoxelWorld();
                int cx = px + 6, cz = pz + 6, cy = 14;
                for (int x = -6; x <= 6; x++) for (int y = 0; y <= 5; y++) for (int z = -6; z <= 6; z++)
                    vw.setBlock(cx + x, cy + y, cz + z, VoxelPalette.AIR_ID);
                camPos = new Vector3f(cx + 5.5f, cy + 2.5f, cz + 5.5f);
                camYaw = FastMath.QUARTER_PI; camPitch = -0.15f;
                vw.rebuildDirtyChunks(stateManager.getState(com.jme3.bullet.BulletAppState.class).getPhysicsSpace());
            });
            add("cave_rebuild", 3f, () -> { });
            shot("cave_ores");
            add("cave_2", 1f, () -> { camYaw = FastMath.QUARTER_PI + FastMath.PI; });
            shot("cave_ores_b");

            // --- Capa: vista bonita ---
            int[] fo = biomeSpots.getOrDefault(Biome.FOREST, pl);
            add("cover_go", 14f, () -> { hud(false); pinnedTime = 0.22f * WorldConfig.DayNight.CYCLE_SECONDS; cam(fo[0], fo[1], 14f, 0.3f, -0.18f); });
            shot("cover_a");
            add("cover_go2", 2f, () -> { pinnedTime = 0f; });
            shot("cover_b");

            add("quit", 1f, () -> stop());

            if (ONLY != null) {
                List<Step> keep = new ArrayList<>();
                for (Step s : steps) {
                    String n = s.name();
                    if (n.equals("menu") || n.equals("start") || n.equals("setup") || n.equals("quit") || java.util.Arrays.stream(ONLY.split(",")).anyMatch(n::startsWith)) keep.add(s);
                }
                steps.clear(); steps.addAll(keep);
            }
        }

        @Override
        public void update(float tpf) {
            DayNightAppState dn = stateManager.getState(DayNightAppState.class);
            if (dn != null && pinnedTime != null) set(dn, DayNightAppState.class, "secondsElapsed", pinnedTime);
            if (camPos != null && stateManager.getState(PlayerAppState.class) != null && !pas().isEnabled()) {
                cam.setLocation(camPos);
                float cp = FastMath.cos(camPitch);
                cam.lookAtDirection(new Vector3f(-FastMath.sin(camYaw) * cp, FastMath.sin(camPitch), -FastMath.cos(camYaw) * cp), Vector3f.UNIT_Y);
            }
            if (pendingShot) {
                shots.setFileName(pendingName);
                shots.takeScreenshot();
                System.out.println("[cap] shot " + pendingName);
                pendingShot = false;
            }
            timer -= tpf;
            if (timer > 0 || idx >= steps.size()) return;
            Step s = steps.get(idx++);
            System.out.println("[cap] step " + s.name());
            s.action().run();
            timer = s.delay();
        }
    }
}
