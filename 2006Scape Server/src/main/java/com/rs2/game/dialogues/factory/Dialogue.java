package com.rs2.game.dialogues.factory;

import java.util.Arrays;
import java.util.List;

/** Astraeus dialogue base type, retained in its own package to coexist with the packet handler. */
public abstract class Dialogue {
    public static final List<Integer> DIALOGUE_BUTTONS = Arrays.asList(
            2461, 2471, 2482, 2494, 2462, 2472, 2483, 2495, 2496, 2473, 2484, 2497, 2485, 2498,
            9157, 9158, 9167, 9168, 9169, 9178, 9179, 9180, 9181, 9190, 9191, 9192, 9193, 9194);

    public abstract void sendDialogues(DialogueFactory factory);

    public static boolean isDialogueButton(int button) {
        return DIALOGUE_BUTTONS.contains(button);
    }
}
