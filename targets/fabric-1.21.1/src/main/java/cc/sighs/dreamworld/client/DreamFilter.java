package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.DreamWorld;
import cc.sighs.dreamworld.mixin.client.PostChainAccessor;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The world pass behind the dream plane.
 *
 * <p>The pass reconstructs the world position of every pixel from the depth buffer and the inverse
 * projection, then compares it with a vertical plane that sweeps along the direction the player
 * faced when the transition began. The passed side is the new layer; the renderer paints the dream
 * side with the dream palette while the world underneath stays reality, which is the side that can
 * be simulated from either direction.</p>
 *
 * <p>The plane keeps a world anchor: turning the camera changes where the line lies on screen but
 * not where it is in the world. Entering sweeps forward with the dream behind the line; waking runs
 * the same path backwards, so reality returns from the distance towards the player. The travel uses
 * a fast-slow-fast profile: the line rushes in, lingers around the player and rushes out. The sky
 * has no depth, so its pixels are compared against the plane on a shell at the same range; that lets
 * the line cross the sky as the plane advances instead of staying on the horizon.</p>
 *
 * <p>The chain runs on the finished level texture at {@code AFTER_LEVEL}, before the GUI, so the
 * line belongs to the world view and the HUD is never touched. It needs the depth attachment of
 * {@code minecraft:main} as an auxiliary target ({@code minecraft:main:depth}).</p>
 */
public final class DreamFilter {
    private static final ResourceLocation CHAIN =
            ResourceLocation.fromNamespaceAndPath(DreamWorld.MOD_ID, "shaders/post/dream_filter.json");
    private static final Logger LOGGER = LoggerFactory.getLogger("DreamWorld/DreamFilter");

    /** A few blocks of margin past each edge, so the line fully clears the visible range. */
    private static final float EDGE_MARGIN = 4.0F;

    /** Reused per frame; the inverse projection is the same work a per-pixel inverse would do. */
    private static final Matrix4f INVERSE_PROJECTION = new Matrix4f();

    private static PostChain chain;
    private static int chainWidth = -1;
    private static int chainHeight = -1;
    private static boolean failed;

    private static int capturedGeneration = Integer.MIN_VALUE;
    /** The player's render distance in blocks, captured for the whole transition. */
    private static float capturedRange = 128.0F;
    /** Shared geometry; this target only turns its coordinates into uniforms. */
    private static DreamPlane plane;

    private DreamFilter() {
    }

    /** Wires the shared transition to this target's renderer; called from client mod construction. */
    public static void install() {
        DreamTransition.installRenderer(DreamFilter::available, DreamFilter::rebuildBlockMeshes);
    }

    /** {@return whether the chain loads, so the transition can rely on the plane} */
    public static boolean available() {
        return chain() != null;
    }

    /**
     * Loads the chain ahead of the first transition, so the dream state packet never has to compile a
     * shader on the client thread.
     */
    public static void prewarm() {
        if (chain == null && !failed) {
            chain();
        }
    }

    /**
     * Draws the plane over the finished level.
     *
     * <p>Called from {@code RenderLevelStageEvent.Stage.AFTER_LEVEL}, which is after terrain,
     * entities, particles and weather, and before the hand and the GUI.</p>
     */
    public static void render(float partialTick, Camera camera) {
        if (!DreamTransition.active() || camera == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        if (DreamTransition.generation() != capturedGeneration) {
            capturePlane(player);
        }
        if (plane == null) {
            return;
        }

        float progress = DreamTransition.progress(partialTick);
        float simulation = DreamTransition.simulation(progress);
        float glow = DreamTransition.glow(progress);
        if (simulation <= 0.001F && glow <= 0.001F) {
            return;
        }
        PostChain current = chain();
        if (current == null) {
            DreamTransition.abort();
            DreamBlink.trigger();
            return;
        }

        float half = plane.half();
        float eased = DreamTransition.planeEase(DreamTransition.planeProgress(progress));
        Vec3 planePoint = new Vec3(plane.pointX(eased), plane.pointY(), plane.pointZ(eased));
        Vec3 planeNormal = new Vec3(plane.normalX(), 0.0D, plane.normalZ());
        INVERSE_PROJECTION.set(RenderSystem.getProjectionMatrix()).invert();

        Vec3 left = toVec3(camera.getLeftVector());
        Vec3 right = new Vec3(-left.x, -left.y, -left.z);
        pushUniforms(current, INVERSE_PROJECTION, camera.getPosition(), right,
                toVec3(camera.getUpVector()), toVec3(camera.getLookVector()), planePoint,
                planeNormal, DreamTransition.direction() > 0.0F ? -1.0F : 1.0F,
                simulation, glow, DreamTransition.visualPaletteSwapped() ? 1.0F : 0.0F,
                half, clock());
        try {
            current.process(partialTick);
        } catch (RuntimeException exception) {
            // A broken chain must not take the frame down; drop it and fall back to the blink on the
            // next transition.
            closeChain();
            LOGGER.warn("Dream plane pass failed; falling back to the blink", exception);
            DreamTransition.abort();
            DreamBlink.trigger();
        }
    }

    /** Captures the world anchor and the sweep direction of one transition. */
    private static void capturePlane(LocalPlayer player) {
        capturedGeneration = DreamTransition.generation();
        // The sweep covers exactly what the player can currently see; changing the video settings
        // changes the distance, not the duration, so the whole animation stays around 6.5 seconds.
        capturedRange = Math.max(32.0F, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F);
        Vec3 feet = player.position();
        // The shared geometry captures the direction and both ends of the travel; waking flips it,
        // so reality returns from the distance towards the player.
        plane = new DreamPlane(feet.x, feet.y, feet.z, player.getYRot(), capturedRange,
                EDGE_MARGIN, DreamTransition.direction() > 0.0F);
    }

    /**
     * 1.20.1's camera returns JOML vectors for its side/up axes but {@link Vec3} for position and
     * look direction; the shader uniforms all speak {@link Vec3}.
     */
    private static Vec3 toVec3(Vector3f value) {
        return new Vec3(value.x, value.y, value.z);
    }

    /** Seconds on a short loop, used for the shimmer and the data stream. */
    private static float clock() {
        return (float) ((System.nanoTime() / 1.0E9) % 1000.0);
    }

    /**
     * Writes every per-frame uniform in one walk over the passes.
     *
     * <p>The plane geometry is uploaded once per frame, not per pixel: the shader only reconstructs
     * the world position with the inverse projection and compares it with this plane.</p>
     */
    private static void pushUniforms(PostChain postChain, Matrix4f inverseProjection, Vec3 cameraPos,
            Vec3 cameraRight, Vec3 cameraUp, Vec3 cameraForward, Vec3 planePoint, Vec3 planeNormal,
            float dreamSide, float simulation, float glow, float paletteSwap, float skyDistance,
            float clock) {
        for (PostPass pass : ((PostChainAccessor) postChain).dreamworld$passes()) {
            EffectInstance effect = pass.getEffect();
            setMatrix(effect, "InvProjMat", inverseProjection);
            setVec3(effect, "CameraPos", cameraPos);
            setVec3(effect, "CameraRight", cameraRight);
            setVec3(effect, "CameraUp", cameraUp);
            setVec3(effect, "CameraForward", cameraForward);
            setVec3(effect, "PlanePoint", planePoint);
            setVec3(effect, "PlaneNormal", planeNormal);
            setFloat(effect, "DreamSide", dreamSide);
            setFloat(effect, "Simulation", simulation);
            setFloat(effect, "Glow", glow);
            setFloat(effect, "PaletteSwap", paletteSwap);
            setFloat(effect, "SkyDistance", skyDistance);
            setFloat(effect, "Clock", clock);
        }
    }

    private static void setFloat(EffectInstance effect, String name, float value) {
        Uniform uniform = effect.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }

    private static void setVec3(EffectInstance effect, String name, Vec3 value) {
        Uniform uniform = effect.getUniform(name);
        if (uniform != null) {
            uniform.set((float) value.x, (float) value.y, (float) value.z);
        }
    }

    private static void setMatrix(EffectInstance effect, String name, Matrix4f value) {
        Uniform uniform = effect.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }

    /** Rebuilds the chunk meshes when the baked palette flips during the final cross-fade. */
    private static void rebuildBlockMeshes() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.levelRenderer != null) {
            minecraft.levelRenderer.allChanged();
        }
    }

    /**
     * Loads the chain on first use and keeps it in step with the window size.
     *
     * <p>Failure is reported once and disables the chain, so a missing shader leaves the blink as
     * the only visible effect instead of a half transition.</p>
     */
    private static PostChain chain() {
        if (failed) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getWindow() == null || minecraft.getMainRenderTarget() == null) {
            return null;
        }
        int width = minecraft.getWindow().getWidth();
        int height = minecraft.getWindow().getHeight();
        if (chain == null) {
            try {
                chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(),
                        minecraft.getMainRenderTarget(), CHAIN);
                chain.resize(width, height);
                chainWidth = width;
                chainHeight = height;
            } catch (IOException | RuntimeException exception) {
                failed = true;
                chain = null;
                LOGGER.warn("Dream plane chain {} could not be loaded", CHAIN, exception);
                return null;
            }
        } else if (width != chainWidth || height != chainHeight) {
            chain.resize(width, height);
            chainWidth = width;
            chainHeight = height;
        }
        return chain;
    }

    private static void closeChain() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
        chainWidth = -1;
        chainHeight = -1;
    }

    /** Drops the chain on a resource reload; the shaders behind it have been replaced. */
    public static SimplePreparableReloadListener<Void> reloadListener() {
        return new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void value, ResourceManager manager, ProfilerFiller profiler) {
                closeChain();
                failed = false;
            }
        };
    }
}
