package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.Dog;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Item;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.jme3.light.AmbientLight;
import com.jme3.material.MatParam;
import com.jme3.scene.SceneGraphVisitorAdapter;
import com.jme3.texture.Texture;
import com.jme3.math.Quaternion;
import jogo.gameobject.character.Npc;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;

public class RenderAppState extends BaseAppState {

    private final Node rootNode;
    private final AssetManager assetManager;
    private final GameRegistry registry;
    private final RenderIndex renderIndex;

    private Node gameNode;
    private final Map<GameObject, Spatial> instances = new HashMap<>();

    private final Map<GameObject, Map<Dog.Sound, AudioNode>> dogSounds = new HashMap<>(); // Guarda os sons do cão

    public RenderAppState(Node rootNode, AssetManager assetManager, GameRegistry registry, RenderIndex renderIndex) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.registry = registry;
        this.renderIndex = renderIndex;
    }

    @Override
    protected void initialize(Application app) {
        gameNode = new Node("GameObjects");
        gameNode.addLight(new AmbientLight(ColorRGBA.White.mult(1.2f))); // Luz para iluminar os npcs
        rootNode.attachChild(gameNode);
    }

    @Override
    public void update(float tpf) {

        // Obter a posição do jogador para o aúdio ser posicional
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
            Spatial s = instances.get(obj);
            if (s == null) {
                s = createSpatialFor(obj);
                if (s != null) {
                    gameNode.attachChild(s);
                    instances.put(obj, s);
                    renderIndex.register(s, obj);
                }
            }
            if (s != null) {
                Vec3 p = obj.getPosition();
                s.setLocalTranslation(new Vector3f(p.x, p.y, p.z));
                if (obj instanceof Npc npc) {
                    // Atualizar a rotação do NPC com base na direção que ele está a olhar
                    s.setLocalRotation(new Quaternion().fromAngleAxis(npc.getHeading(), Vector3f.UNIT_Y));
                }
                // Tocar o som do cão
                if (obj instanceof Dog dog) {
                    playDogSound(dog, s);
                }
            }
        }

        // Cleanup: remove spatials for objects no longer in registry
        var it = instances.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (!alive.contains(e.getKey())) {
                Map<Dog.Sound, AudioNode> sounds = dogSounds.remove(e.getKey());
                if (sounds != null) {
                    for (AudioNode audio : sounds.values()) {
                        if (audio != null) {
                            audio.stop();
                            audio.removeFromParent();
                        }
                    }
                }
                Spatial s = e.getValue();
                renderIndex.unregister(s);
                if (s.getParent() != null)
                    s.removeFromParent();
                it.remove();
            }
        }
    }

    private Spatial createSpatialFor(GameObject obj) {
        // TODO This could be set inside each GameObject!
        if (obj instanceof Player) {
            Geometry g = new Geometry(obj.getName(), new Cylinder(16, 16, 0.35f, 1.4f, true));
            g.setMaterial(colored(ColorRGBA.Green));
            return g;
        } else if (obj instanceof Dog) {
            return createDogSpatial(obj);
        } else if (obj instanceof Item) {
            Geometry g = new Geometry(obj.getName(), new Box(0.3f, 0.3f, 0.3f));
            g.setMaterial(colored(ColorRGBA.Yellow));
            return g;
        }
        return null;
    }

    // Criar um cão com base no modelo, em caso de falha usa um fallback
    private Spatial createDogSpatial(GameObject obj) {
        try {
            Spatial model = assetManager.loadModel("Models/wolf.gltf"); // Carregar o modelo do cão
            convertToLighting(model);
            model.setLocalScale(1.0f);
            model.rotate(0f, FastMath.PI, 0f);

            Node holder = new Node(obj.getName());
            holder.attachChild(model);
            return holder;
        } catch (Exception e) {
            System.out.println("Could not load " + "Models/wolf.gltf" + ", using fallback: " + e.getMessage());
            return createFallbackDog(obj);
        }
    }

    private Spatial createFallbackDog(GameObject obj) {
        Node dog = new Node(obj.getName());
        float[][] legs = { { -0.13f, -0.3f }, { 0.13f, -0.3f }, { -0.13f, 0.3f }, { 0.13f, 0.3f } };
        for (float[] l : legs) {
            dog.attachChild(
                    part(new Box(0.06f, 0.15f, 0.06f), l[0], 0.15f, l[1], new ColorRGBA(0.45f, 0.28f, 0.1f, 1f)));
        }
        dog.attachChild(part(new Box(0.2f, 0.2f, 0.45f), 0f, 0.5f, 0f, new ColorRGBA(0.55f, 0.35f, 0.15f, 1f)));
        dog.attachChild(part(new Box(0.18f, 0.18f, 0.18f), 0f, 0.7f, -0.55f, new ColorRGBA(0.65f, 0.45f, 0.2f, 1f)));
        dog.attachChild(part(new Box(0.04f, 0.04f, 0.2f), 0f, 0.65f, 0.55f, ColorRGBA.DarkGray));
        return dog;
    }

    private Geometry part(Box box, float x, float y, float z, ColorRGBA color) {
        Geometry g = new Geometry("part", box);
        g.setMaterial(colored(color));
        g.setLocalTranslation(x, y, z);
        return g;
    }

    // Converte o model para usar iluminação, preservando texturas e cores
    private void convertToLighting(Spatial model) {
        // Percorre a árvore de cena e substitui os materiais por materiais de
        // iluminação
        model.depthFirstTraversal(new SceneGraphVisitorAdapter() {
            @Override
            public void visit(Geometry g) {
                Material old = g.getMaterial(); // Preserva a textura e a cor do material antigo

                MatParam texParam = old.getParam("BaseColorMap");
                if (texParam == null)
                    texParam = old.getParam("DiffuseMap");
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

    // Reproduz o som do cão
    private void playDogSound(Dog dog, Spatial s) {
        if (dog.isDead())
            return;
        Dog.Sound sound = dog.consumeSound();
        if (sound == Dog.Sound.NONE)
            return;

        String path = switch (sound) {
            case BARK -> "Sounds/dog/bark.ogg";
            case ANGRY_BARK -> "Sounds/dog/angryBark.ogg";
            case CRY -> "Sounds/dog/cry.ogg";
            default -> null;
        };
        if (path == null)
            return;

        Map<Dog.Sound, AudioNode> perDog = dogSounds.computeIfAbsent(dog, d -> new HashMap<>());
        AudioNode node = perDog.computeIfAbsent(sound, snd -> {
            try {
                AudioNode a = new AudioNode(assetManager, path, AudioData.DataType.Buffer);
                a.setPositional(true);
                a.setRefDistance(3f);
                a.setMaxDistance(40f);
                a.setLooping(false);
                gameNode.attachChild(a);
                return a;
            } catch (Exception e) {
                System.out.println("Could not load dog sound (" + path + "): " + e.getMessage());
                return null;
            }
        });

        if (node != null) {
            node.setLocalTranslation(s.getLocalTranslation());
            node.stop();
            node.play();
        }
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
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}
