package com.rs2.game.dialogues.factory;

/** Chainable statement without character heads. */
public class StatementDialogue implements Chainable {
    private final String[] lines;

    public StatementDialogue(String... lines) {
        this.lines = lines;
    }

    public String[] getLines() { return lines; }

    @Override
    public void accept(DialogueFactory factory) {
        factory.sendStatement(this);
    }
}
