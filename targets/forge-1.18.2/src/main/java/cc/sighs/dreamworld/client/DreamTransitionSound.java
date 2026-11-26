package cc.sighs.dreamworld.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The sound that marks the start of a filter sweep.
 *
 * <p>{@code block.amethyst_block.chime} is the 1.18.2 stand-in for the warden's emerge swell: it is
 * a clear, glassy chime that rises with the line and settles on the layer flip, and it keeps the
 * warm dream tone instead of the warden's growl. It is played at half volume and pitched up, so the
 * same cue reads as "the mirror is moving" rather than as a cave sound.</p>
 *
 * <p>The sound is ambient-category and strictly local: {@code playLocalSound} hands it to this
 * client's sound manager only, so it follows the ambient slider, is never sent to another player and
 * needs no entity or packet.</p>
 */
public final class DreamTransitionSound {
    private static final float VOLUME = 0.5F;
    private static final float ENTER_PITCH = 1.75F;
    private static final float LEAVE_PITCH = 1.6F;

    private DreamTransitionSound() {
    }

    /** Wires the sound into the shared transition; called from client mod construction. */
    public static void install() {
        DreamTransition.installSound(DreamTransitionSound::play);
    }

    private static void play() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        float pitch = DreamTransition.direction() > 0.0F ? ENTER_PITCH : LEAVE_PITCH;
        // Local-only by construction: this overload plays on this ClientLevel and sends nothing.
        level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, VOLUME, pitch, false);
    }
}
