package com.rs2.net.packets.impl;

import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.game.items.impl.RareProtection;
import com.rs2.game.players.Player;
import com.rs2.game.players.PlayerHandler;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.util.Misc;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticItemList.*;

/**
 * @author JaydenD12/Jaydennn
 */

public class ItemOnPlayer implements PacketType {

	@Override
	public void processPacket(Player player, Packet packet) {
		final int playerId = packet.readUnsignedWord();
		final int slot = packet.readSignedWordBigEndian();
		if (playerId < 0 || playerId >= PlayerHandler.players.length || PlayerHandler.players[playerId] == null) {
			return;
		}
		if (slot < 0 || slot >= player.playerItems.length) {
			return;
		}
		final int itemId = player.playerItems[slot] - 1;
		player.endCurrentTask();
		Player o = PlayerHandler.players[playerId];

		boolean reached = player.goodDistance(player.getX(), player.getY(), o.getX(), o.getY(), 1)
				&& Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel, o.getX(), o.getY(), 1);
		if (reached) {
			handleItemOnPlayer(player, o, itemId);
			return;
		}

		if (!player.isMoving && player.wQueueReadPtr == player.wQueueWritePtr && player.newWalkCmdSteps == 0) {
			PathFinder.getPathFinder().findRoute(player, o.getX(), o.getY(), true, 1, 1);
		}

		CycleEventHandler.getSingleton().addEvent(player, new CycleEvent() {
			@Override
			public void execute(CycleEventContainer container) {
				Player target = PlayerHandler.players[playerId];
				if (target == null || target.isDead || player.isDead || player.disconnected) {
					container.stop();
					return;
				}
				if (player.goodDistance(player.getX(), player.getY(), target.getX(), target.getY(), 1)
						&& Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel, target.getX(), target.getY(), 1)) {
					player.stopMovement();
					handleItemOnPlayer(player, target, itemId);
					container.stop();
					return;
				}
				if (!player.isMoving && player.wQueueReadPtr == player.wQueueWritePtr && player.newWalkCmdSteps == 0) {
					player.getPacketSender().sendMessage("I can't reach that.");
					container.stop();
				}
			}

			@Override
			public void stop() {
			}
		}, 1);
	}

	private void handleItemOnPlayer(Player player, Player o, int itemId) {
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
