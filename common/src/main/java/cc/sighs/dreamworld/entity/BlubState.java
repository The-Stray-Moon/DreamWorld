package cc.sighs.dreamworld.entity;

import java.util.Locale;

/**
 * The three orders a tamed Blub can be given with an empty hand.
 */
public enum BlubState {
    /** Walk to the owner and stay close. */
    FOLLOW,
    /** Stay where it is and rest. */
    IDLE,
    /** Wander freely around a fixed center. */
    PATROL;

    private static final BlubState[] VALUES = values();

    /** {@return the next order in the empty-hand cycle} */
    public BlubState next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    /** {@return the translation key of this order's action-bar message} */
    public String messageKey() {
        return "message.dreamworld.blub." + name().toLowerCase(Locale.ROOT);
    }

    /** {@return the saved order with this name, falling back to {@link #FOLLOW}} */
    public static BlubState byName(String name) {
        for (BlubState state : VALUES) {
            if (state.name().equals(name)) {
                return state;
            }
        }
        return FOLLOW;
    }
}
