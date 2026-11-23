package com.rs2.game.dialogues;

import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;

/** Continues either a legacy dialogue or an active factory dialogue. */
public class Dialogue implements PacketType {
	@Override
	public void processPacket(Player player, Packet packet) {
		if (player.getDialogueFactory().isActive()) {
			player.getDialogueFactory().execute();
			return;
		}
		if (player.nextChat > 0) {
			player.getDialogueHandler().sendDialogues(player.nextChat, player.talkingNpc);
		} else {
			player.getDialogueHandler().sendDialogues(0, -1);
		}
	}
}
