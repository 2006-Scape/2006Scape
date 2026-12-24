package com.rs2.game.dialogues.factory;

import com.rs2.game.dialogues.ChatEmotes;
import com.rs2.game.npcs.NpcHandler;
import com.rs2.game.players.Player;
import com.rs2.util.Misc;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Port of Astraeus's chain-based dialogue factory, adapted to 2006Scape's
 * player and packet APIs.
 */
public final class DialogueFactory {
    private static final Logger logger = Logger.getLogger(DialogueFactory.class.getName());
    private static final int MAXIMUM_LENGTH = 100;

    private final Queue<Chainable> chain = new ArrayDeque<>();
    private final Player player;
    private boolean active;
    private Optional<Runnable> nextAction = Optional.empty();

    public DialogueFactory(Player player) {
        this.player = player;
    }

    public Queue<Chainable> getChain() { return chain; }
    public Player getPlayer() { return player; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Optional<Runnable> getNextAction() { return nextAction; }
    public void setNextAction(Optional<Runnable> nextAction) { this.nextAction = nextAction; }
    public boolean getActive() { return active; }
    public Optional<Dialogue> getDialogue() { return player.getDialogue(); }
    public Optional<OptionDialogue> getOptionDialogue() { return player.getOptionDialogue(); }

    public DialogueFactory sendDialogue(Dialogue dialogue) {
        player.setDialogue(Optional.of(dialogue));
        dialogue.sendDialogues(this);
        return this;
    }

    public DialogueFactory onAction(Runnable action) {
        setNextAction(Optional.of(action));
        return this;
    }

    public DialogueFactory onNext() {
        return execute();
    }

    public void executeOption(int type, Optional<OptionDialogue> option) {
        if (!option.isPresent() || type < 0 || type >= option.get().getActions().size()) return;
        player.setOptionDialogue(Optional.empty());
        option.get().getActions().get(type).run();
        execute();
    }

    /** Routes a server button action to the active factory option, if applicable. */
    public boolean handleButton(int button) {
        int option = getOptionIndex(button);
        if (!active) return false;
        if (player.getOptionDialogue().isPresent()) {
            if (option < 0) return false;
            executeOption(option, player.getOptionDialogue());
            return true;
        }
        if (!Dialogue.isDialogueButton(button)) return false;
        onNext();
        return true;
    }

    public void clear() {
        chain.clear();
        nextAction = Optional.empty();
        player.setDialogue(Optional.empty());
        player.setOptionDialogue(Optional.empty());
        active = false;
    }

    private DialogueFactory append(Chainable entry) {
        chain.add(entry);
        return this;
    }

    public DialogueFactory execute() {
        if (chain.peek() != null) {
            Chainable entry = chain.poll();
            if (entry instanceof OptionDialogue) player.setOptionDialogue(Optional.of((OptionDialogue) entry));
            active = true;
            entry.accept(this);
        } else if (nextAction.isPresent()) {
            Runnable action = nextAction.get();
            nextAction = Optional.empty();
            action.run();
        } else {
            finish();
        }
        return this;
    }

    public DialogueFactory executeNoClose() {
        if (chain.peek() != null) {
            Chainable entry = chain.poll();
            if (entry instanceof OptionDialogue) player.setOptionDialogue(Optional.of((OptionDialogue) entry));
            active = true;
            entry.accept(this);
        } else if (nextAction.isPresent()) {
            Runnable action = nextAction.get();
            nextAction = Optional.empty();
            action.run();
        } else {
            active = false;
        }
        return this;
    }

    private void finish() {
        player.getPacketSender().closeAllWindows();
        clear();
    }

    private String appendKeywords(String line) {
        if (line == null) return null;
        line = line.replace("#username", player.playerName == null ? "" : Misc.capitalize(player.playerName));
        if (player.talkingNpc >= 0) {
            line = line.replace("#name", NpcHandler.getNpcListName(player.talkingNpc));
        }
        return line;
    }

    public DialogueFactory sendPlayerChat(String... lines) {
        return append(new PlayerDialogue(lines));
    }

    public DialogueFactory sendPlayerChat(Expression expression, String... lines) {
        return append(new PlayerDialogue(expression, lines));
    }

    DialogueFactory sendPlayerChat(PlayerDialogue dialogue) {
        String[] lines = dialogue.getLines();
        validateLength(lines);
        player.getDialogueHandler().sendPlayerChat(toChatEmote(dialogue.getExpression()),
                applyKeywords(lines));
        return this;
    }

    public DialogueFactory sendNpcChat(String... lines) {
        return append(new NpcDialogue(lines));
    }

    public DialogueFactory sendNpcChat(Expression expression, String... lines) {
        return append(new NpcDialogue(expression, lines));
    }

    public DialogueFactory sendNpcChat(int id, String... lines) {
        return append(new NpcDialogue(id, lines));
    }

    public DialogueFactory sendNpcChat(int id, Expression expression, String... lines) {
        return append(new NpcDialogue(id, expression, lines));
    }

    DialogueFactory sendNpcChat(NpcDialogue dialogue) {
        int npcId = dialogue.getId() == -1 ? player.talkingNpc : dialogue.getId();
        if (npcId < 0) {
            logger.log(Level.WARNING, "Cannot display NPC dialogue without an NPC id.");
            return this;
        }
        player.talkingNpc = npcId;
        String[] lines = dialogue.getLines();
        validateLength(lines);
        player.getDialogueHandler().sendNpcChat(npcId,
                toChatEmote(dialogue.getExpression()), applyKeywords(lines));
        return this;
    }

    public DialogueFactory sendOption(String option1, Runnable action1, String option2,
                                      Runnable action2) {
        return append(new OptionDialogue(option1, action1, option2, action2));
    }

    public DialogueFactory sendOptionWithHeader(String header, String option1, Runnable action1,
                                                String option2, Runnable action2) {
        return append(new OptionDialogue(header, option1, action1, option2, action2));
    }

    public DialogueFactory sendOption(String option1, Runnable action1, String option2,
                                      Runnable action2, String option3, Runnable action3) {
        return append(new OptionDialogue(option1, action1, option2, action2, option3, action3));
    }

    public DialogueFactory sendOption(String option1, Runnable action1, String option2,
                                      Runnable action2, String option3, Runnable action3,
                                      String option4, Runnable action4) {
        return append(new OptionDialogue(option1, action1, option2, action2,
                option3, action3, option4, action4));
    }

    public DialogueFactory sendOption(String option1, Runnable action1, String option2,
                                      Runnable action2, String option3, Runnable action3,
                                      String option4, Runnable action4, String option5,
                                      Runnable action5) {
        return append(new OptionDialogue(option1, action1, option2, action2,
                option3, action3, option4, action4, option5, action5));
    }

    DialogueFactory sendOption(OptionDialogue dialogue) {
        String[] options = dialogue.getLines();
        validateLength(options);
        player.getDialogueHandler().sendOption(applyKeywords(options));
        if (dialogue.getHeader() != null && options.length == 2) {
            player.getPacketSender().sendString(dialogue.getHeader(), 2460);
        }
        return this;
    }

    public DialogueFactory sendStatement(String... lines) {
        validateLength(lines);
        return append(new StatementDialogue(lines));
    }

    DialogueFactory sendStatement(StatementDialogue dialogue) {
        validateLength(dialogue.getLines());
        String[] lines = applyKeywords(dialogue.getLines());
        if (lines.length <= 4) {
            player.getDialogueHandler().sendStatement(lines);
        } else if (lines.length == 5) {
            int[] childIds = {375, 376, 377, 378, 379};
            for (int i = 0; i < lines.length; i++) {
                player.getPacketSender().sendString(lines[i], childIds[i]);
            }
            player.getPacketSender().sendString("Click here to continue", 380);
            player.getPacketSender().sendChatInterface(374);
        } else {
            logger.log(Level.SEVERE, "Invalid statement dialogue line length: " + lines.length);
        }
        return this;
    }

    private ChatEmotes toChatEmote(Expression expression) {
        for (ChatEmotes emote : ChatEmotes.values()) {
            if (ChatEmotes.getAnimId(emote) == expression.getId()) return emote;
        }
        return ChatEmotes.DEFAULT;
    }

    private String[] applyKeywords(String[] lines) {
        return Arrays.stream(lines).map(this::appendKeywords).toArray(String[]::new);
    }

    private void validateLength(String... text) {
        if (Arrays.stream(text).filter(Objects::nonNull).anyMatch(line -> line.length() > MAXIMUM_LENGTH)) {
            throw new IllegalStateException("Dialogue length too long, maximum length is: " + MAXIMUM_LENGTH);
        }
    }

    private int getOptionIndex(int button) {
        switch (button) {
            case 9157: case 9167: case 9178: case 9190:
            case 2461: case 2471: case 2482: case 2494: return 0;
            case 9158: case 9168: case 9179: case 9191:
            case 2462: case 2472: case 2483: case 2495: return 1;
            case 9169: case 9180: case 9192:
            case 2473: case 2484: case 2496: return 2;
            case 9181: case 9193: case 2485: case 2497: return 3;
            case 9194: case 2498: return 4;
            default: return -1;
        }
    }
}
