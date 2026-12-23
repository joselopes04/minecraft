package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetLoadException;
import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.light.AmbientLight;
import com.jme3.material.MatParam;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.SceneGraphVisitorAdapter;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.texture.Texture;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.Npc;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Desenha os GameObjects registados (jogador, NPCs): cria e remove os modelos 3D, acompanha as
 * posições e direções, toca os sons dos NPCs e ajusta a luz deles ao ciclo dia/noite.
 */
public class RenderAppState extends BaseAppState {

    private final Node rootNode;
    private final AssetManager assetManager;
    private final GameRegistry registry;
    private final RenderIndex renderIndex;

    private Node gameNode;
    private AmbientLight npcLight; // luz dos NPCs (varia com o dia/noite)
    private final Map<GameObject, Spatial> instances = new HashMap<>();
    private final Map<GameObject, Map<String, AudioNode>> entitySounds = new HashMap<>();

    /**
     * Cria o AppState de desenho.
     *
     * @param rootNode nó da cena onde ficam os modelos
     * @param assetManager para carregar modelos e sons
     * @param registry objetos do jogo a desenhar
     * @param renderIndex onde se registam os modelos (para a interação os encontrar)
     */
    public RenderAppState(Node rootNode, AssetManager assetManager, GameRegistry registry, RenderIndex renderIndex) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.registry = registry;
        this.renderIndex = renderIndex;
    }

    @Override
    protected void initialize(Application app) {
        gameNode = new Node("GameObjects");
        npcLight = new AmbientLight(ColorRGBA.White.mult(1.2f)); // Luz para iluminar os npcs
        gameNode.addLight(npcLight);
        rootNode.attachChild(gameNode);
    }

    /**
     * Ajusta a luz dos NPCs à luminosidade do ciclo dia/noite.
     *
     * @param b luminosidade (1 = dia)
     */
    public void setBrightness(float b) {
        if (npcLight != null) npcLight.setColor(ColorRGBA.White.mult(1.2f * b));
    }

    @Override
    public void update(float tpf) {
        // Obter a posição do jogador para o áudio ser posicional
        var listener = getApplication().getListener();
        var cam = getApplication().getCamera();
        if (listener != null && cam != null) {
            listener.setLocation(cam.getLocation());
            listener.setRotation(cam.getRotation());
        }

        // Ensure each registered object has a spatial and sync position
        var current = registry.getAll();
        Set<GameObject> alive = new HashSet<>(current);

        for (GameObject obj : current) {
            Spatial s = instances.computeIfAbsent(obj, o -> {
                Spatial created = createSpatialFor(o);
                if (created != null) {
                    gameNode.attachChild(created);
                    renderIndex.register(created, o);
                }
                return created;
            });
            if (s == null) {
                continue;
            }

            Vec3 p = obj.getPosition();
            s.setLocalTranslation(new Vector3f(p.x, p.y, p.z));
            if (obj instanceof Npc npc) {
                // Atualizar a rotação do NPC com base na direção que ele está a olhar
                s.setLocalRotation(new Quaternion().fromAngleAxis(npc.getHeading(), Vector3f.UNIT_Y));
            }
            updateEntitySound(obj, s);
        }

        // Cleanup: remove spatials for objects no longer in registry
        var it = instances.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (!alive.contains(e.getKey())) {
                cleanupSounds(e.getKey());
                Spatial s = e.getValue();
                renderIndex.unregister(s);
                if (s != null && s.getParent() != null) {
                    s.removeFromParent();
                }
                it.remove();
            }
        }
    }

    private void updateEntitySound(GameObject obj, Spatial s) {
        Map<String, AudioNode> activeSounds = entitySounds.get(obj);
        if (activeSounds != null) {
            for (AudioNode active : activeSounds.values()) {
                if (active != null) {
                    active.setLocalTranslation(s.getLocalTranslation());
                }
            }
        }

        // Cada NPC sabe qual é o seu som (polimorfismo)
        String path = (obj instanceof Npc npc) ? npc.consumeSoundPath() : null;
        if (path == null) {
            return;
        }

        Map<String, AudioNode> perEntity = entitySounds.computeIfAbsent(obj, k -> new HashMap<>());
        AudioNode node = perEntity.computeIfAbsent(path, p -> {
            try {
                AudioNode a = new AudioNode(assetManager, p, AudioData.DataType.Buffer);
                a.setPositional(true);
                a.setRefDistance(3f);
                a.setMaxDistance(40f);
                a.setLooping(false);
                gameNode.attachChild(a);
                return a;
            } catch (AssetNotFoundException | AssetLoadException e) {
                System.out.println("Could not load sound (" + p + "): " + e.getMessage());
                return null;
            }
        });

        if (node != null) {
            node.setLocalTranslation(s.getLocalTranslation());
            node.stop();
            node.play();
        }
    }

    private void cleanupSounds(GameObject obj) {
        Map<String, AudioNode> sounds = entitySounds.remove(obj);
        if (sounds == null) {
            return;
        }
        for (AudioNode audio : sounds.values()) {
            if (audio != null) {
                audio.stop();
                audio.removeFromParent();
            }
        }
    }

    private Spatial createSpatialFor(GameObject obj) {
        // Os NPCs dão o seu próprio modelo; o jogador e os itens usam formas simples
        if (obj instanceof Player) {
            Geometry g = new Geometry(obj.getName(), new Cylinder(16, 16, 0.35f, 1.4f, true));
            g.setMaterial(colored(ColorRGBA.Green));
            return g;
        } else if (obj instanceof Npc npc) {
            // Cada NPC sabe qual é o seu modelo (polimorfismo)
            return loadModelWithFallback(obj, npc.getModelPath());
        } else if (obj instanceof Item) {
            Geometry g = new Geometry(obj.getName(), new Box(0.3f, 0.3f, 0.3f));
            g.setMaterial(colored(ColorRGBA.Yellow));
            return g;
        }
        return null;
    }

    private Spatial loadModelWithFallback(GameObject obj, String modelPath) {
        try {
            Spatial model = assetManager.loadModel(modelPath);
            convertToLighting(model);
            model.rotate(0f, FastMath.PI, 0f);

            Node holder = new Node(obj.getName());
            holder.attachChild(model);
            return holder;
        } catch (AssetNotFoundException | AssetLoadException e) {
            System.out.println("Could not load " + modelPath + ", using fallback: " + e.getMessage());
            Geometry g = new Geometry(obj.getName(), new Box(0.30f, 0.90f, 0.30f));
            g.setMaterial(colored(new ColorRGBA(0.60f, 0.60f, 0.60f, 1f)));
            g.setLocalTranslation(0f, 0.90f, 0f);
            // Embrulhado num Node para o offset não ser apagado pelo setLocalTranslation de cada frame
            Node holder = new Node(obj.getName());
            holder.attachChild(g);
            return holder;
        }
    }

    // Converte o model para usar iluminação, preservando texturas e cores
    private void convertToLighting(Spatial model) {
        // Percorre a árvore de cena e substitui os materiais por materiais de
        // iluminação
        model.depthFirstTraversal(new SceneGraphVisitorAdapter() {
            @Override
            public void visit(Geometry g) {
                Material old = g.getMaterial(); // Preserva a textura e a cor do material antigo
                if (old == null) return; // geometria sem material: ignora-a em vez de descartar o modelo todo

                MatParam texParam = old.getParam("BaseColorMap");
                if (texParam == null) {
                    texParam = old.getParam("DiffuseMap");
                }
                MatParam colorParam = old.getParam("BaseColor");

                // Cria um novo material de iluminação
                Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
                m.setBoolean("UseMaterialColors", true);
                m.setColor("Ambient", ColorRGBA.White);
                m.setColor("Diffuse", ColorRGBA.White);
                m.setColor("Specular", ColorRGBA.Black);
                m.setFloat("Shininess", 1f);

                if (texParam != null && texParam.getValue() instanceof Texture tex) {
                    m.setTexture("DiffuseMap", tex);
                } else if (colorParam != null && colorParam.getValue() instanceof ColorRGBA c) {
                    m.setColor("Diffuse", c);
                    m.setColor("Ambient", c);
                }

                // Blockbench textures may have transparent pixels
                m.setFloat("AlphaDiscardThreshold", 0.5f);
                g.setMaterial(m);
            }
        });
    }

    private Material colored(ColorRGBA color) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", color.clone());
        m.setColor("Specular", ColorRGBA.White.mult(0.1f));
        m.setFloat("Shininess", 8f);
        return m;
    }

    @Override
    protected void cleanup(Application app) {
        if (gameNode != null) {
            gameNode.removeFromParent();
            gameNode = null;
        }
        instances.clear();
        // Para e desliga da cena todos os sons ativos (cópia das chaves: cleanupSounds remove do mapa)
        new ArrayList<>(entitySounds.keySet()).forEach(this::cleanupSounds);
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}
