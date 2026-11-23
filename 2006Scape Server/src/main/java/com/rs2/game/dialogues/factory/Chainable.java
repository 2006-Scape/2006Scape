package com.rs2.game.dialogues.factory;

import java.util.function.Consumer;

/** Chainable entry used by {@link DialogueFactory}. */
public interface Chainable extends Consumer<DialogueFactory> {
}
