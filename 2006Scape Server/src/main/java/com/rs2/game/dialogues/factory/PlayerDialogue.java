package com.rs2.game.dialogues.factory;

/** Chainable dialogue spoken by the player. */
public class PlayerDialogue implements Chainable {
    private final Expression expression;
    private final String[] lines;

    public PlayerDialogue(String... lines) {
        this(Expression.DEFAULT, lines);
    }

    public PlayerDialogue(Expression expression, String... lines) {
        this.expression = expression;
        this.lines = lines;
    }

    public Expression getExpression() { return expression; }
    public String[] getLines() { return lines; }

    @Override
    public void accept(DialogueFactory factory) {
        factory.sendPlayerChat(this);
    }
}
