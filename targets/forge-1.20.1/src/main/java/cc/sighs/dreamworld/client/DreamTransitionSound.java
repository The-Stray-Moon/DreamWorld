package cc.sighs.dreamworld.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The sound that marks the start of a filter sweep.
 *
 * <p>{@code entity.warden.emerge} is a long, rising swell: it starts with the line and peaks around
 * the moment the cover is complete, which is exactly the layer flip. On its own it is one of the
 * scariest sounds in the game, so it is played at half volume and pitched up to 1.75 - the low growl
 * becomes a glassy chime, closer to a dream than to a cave. Waking uses a slightly lower pitch, as
 * if the same chime settles back down.</p>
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
                SoundEvents.WARDEN_EMERGE, SoundSource.AMBIENT, VOLUME, pitch, false);
    }
}
