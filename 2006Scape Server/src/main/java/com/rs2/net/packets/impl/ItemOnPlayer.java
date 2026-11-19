package com.rs2.net.packets.impl;

import com.rs2.game.items.impl.RareProtection;
import com.rs2.game.players.Player;
import com.rs2.game.players.PlayerHandler;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.util.Misc;

import static com.rs2.game.content.StaticItemList.*;

/**
 * @author JaydenD12/Jaydennn
 */

public class ItemOnPlayer implements PacketType {

	@Override
	public void processPacket(Player player, Packet packet) {
		int playerId = packet.readUnsignedWord();
		int slot = packet.readSignedWordBigEndian();
		if (playerId < 0 || playerId >= PlayerHandler.players.length || PlayerHandler.players[playerId] == null) {
			return;
		}
		if (slot < 0 || slot >= player.playerItems.length) {
			return;
		}
		int itemId = player.playerItems[slot] - 1;
		player.endCurrentTask();
		Player o = PlayerHandler.players[playerId];
		if (!player.goodDistance(player.getX(), player.getY(), o.getX(), o.getY(), 1)) {
			player.getPacketSender().sendMessage("I can't reach that.");
			return;
		}
		switch (itemId) {

		case CHRISTMAS_CRACKER:
			if (RareProtection.CRACKERS) {
				int delete = player.getItemAssistant().getItemAmount(CHRISTMAS_CRACKER);
				player.getItemAssistant().deleteItem(CHRISTMAS_CRACKER, delete);
				player.getPacketSender().sendMessage("You can't do that!");
				return;
			}
			player.turnPlayerTo(o.absX, o.absY);
			o.turnPlayerTo(player.absX, player.absY);
			o.gfx0(176);
			player.gfx0(176);
			player.startAnimation(451);
			o.startAnimation(451);
			player.getPacketSender().sendMessage(
						"You pull the Christmas Cracker...");
			o.getPacketSender().sendMessage(
					player.playerName.toUpperCase() + " need your help... You pull the Christmas Cracker...");
			player.getItemAssistant().deleteItem(CHRISTMAS_CRACKER, 1);
			if (Misc.random(3) == 1) {
				o.forcedText = "Yay! I got the Cracker!";
				o.forcedChatUpdateRequired = true;
				o.getItemAssistant().addItem(1038 + Misc.random(5) * 2, 1);
			} else {
				player.forcedText = "Yay! I got the Cracker!";
				player.forcedChatUpdateRequired = true;
				player.getItemAssistant().addItem(1038 + Misc.random(5) * 2, 1);
			}
			break;
		default:
			player.getPacketSender().sendMessage("Nothing interesting happens.");
			break;
		}
	}
}
