package com.rs2.game.dialogues.factory;

import java.util.ArrayList;
import java.util.List;

/** Chainable option list and its associated actions. */
public final class OptionDialogue implements Chainable {
    private final String[] lines;
    private final List<Runnable> actions = new ArrayList<>();

    public OptionDialogue(String option1, Runnable action1, String option2, Runnable action2) {
        this(new String[]{option1, option2}, action1, action2);
    }

    public OptionDialogue(String option1, Runnable action1, String option2, Runnable action2,
                          String option3, Runnable action3) {
        this(new String[]{option1, option2, option3}, action1, action2, action3);
    }

    public OptionDialogue(String option1, Runnable action1, String option2, Runnable action2,
                          String option3, Runnable action3, String option4, Runnable action4) {
        this(new String[]{option1, option2, option3, option4}, action1, action2, action3, action4);
    }

    public OptionDialogue(String option1, Runnable action1, String option2, Runnable action2,
                          String option3, Runnable action3, String option4, Runnable action4,
                          String option5, Runnable action5) {
        this(new String[]{option1, option2, option3, option4, option5}, action1, action2,
                action3, action4, action5);
    }

    private OptionDialogue(String[] lines, Runnable... actions) {
        this.lines = lines;
        for (Runnable action : actions) this.actions.add(action);
    }

    public String[] getLines() { return lines; }
    public List<Runnable> getActions() { return actions; }

    @Override
    public void accept(DialogueFactory factory) {
        factory.sendOption(this);
    }
}
