package com.rs2.net.packets.impl;

import com.rs2.GameEngine;
import com.rs2.game.content.skills.firemaking.Firemaking;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;

import static com.rs2.game.content.StaticItemList.*;

public class ItemOnGroundItem implements PacketType {

	@Override
	public void processPacket(Player player, Packet packet) {
		packet.readSignedWordBigEndian();
		int itemUsed = packet.readSignedWordA();
		int groundItem = packet.readUnsignedWord();
		int gItemY = packet.readSignedWordA();
		int itemUsedSlot = packet.readSignedWordBigEndianA();
		int gItemX = packet.readUnsignedWord();
		if (!player.getItemAssistant().playerHasItem(itemUsed, 1, itemUsedSlot)) {
			return;
		}
		if (!GameEngine.itemHandler.itemExists(groundItem, gItemX, gItemY)) {
			return;
		}
		if (!player.goodDistance(player.getX(), player.getY(), gItemX, gItemY, 1)) {
			player.getPacketSender().sendMessage("I can't reach that.");
			return;
		}

		player.endCurrentTask();

		switch (itemUsed) {
		case TINDERBOX:
		case BLUE_FIRELIGHTER:
		case GREEN_FIRELIGHTER:
		case RED_FIRELIGHTER:
			Firemaking.attemptFire(player, itemUsed, groundItem, gItemX, gItemY, true);
			break;

		default:
			if (player.playerRights == 3) {
				System.out.println("ItemUsed " + itemUsed + " on Ground Item "
						+ groundItem);
			}
			break;
		}
	}

}
