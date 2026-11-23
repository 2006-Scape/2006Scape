package com.rs2.game.dialogues.factory;

/** Chainable dialogue spoken by an NPC. */
public final class NpcDialogue implements Chainable {
    private int id = -1;
    private final Expression expression;
    private final String[] lines;

    public NpcDialogue(String... lines) {
        this(Expression.DEFAULT, lines);
    }

    public NpcDialogue(Expression expression, String... lines) {
        this.expression = expression;
        this.lines = lines;
    }

    public NpcDialogue(int id, String... lines) {
        this(id, Expression.DEFAULT, lines);
    }

    public NpcDialogue(int id, Expression expression, String... lines) {
        this.id = id;
        this.expression = expression;
        this.lines = lines;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Expression getExpression() { return expression; }
    public String[] getLines() { return lines; }

    @Override
    public void accept(DialogueFactory factory) {
        factory.sendNpcChat(this);
    }
}
