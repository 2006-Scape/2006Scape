package com.rs2.net.packets.impl;

import com.rs2.GameEngine;
import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.game.content.skills.firemaking.Firemaking;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticItemList.*;

public class ItemOnGroundItem implements PacketType {

	@Override
	public void processPacket(final Player player, Packet packet) {
		packet.readSignedWordBigEndian();
		final int itemUsed = packet.readSignedWordA();
		final int groundItem = packet.readUnsignedWord();
		final int gItemY = packet.readSignedWordA();
		final int itemUsedSlot = packet.readSignedWordBigEndianA();
		final int gItemX = packet.readUnsignedWord();
		if (!player.getItemAssistant().playerHasItem(itemUsed, 1, itemUsedSlot)) {
			return;
		}
		if (!GameEngine.itemHandler.itemExists(groundItem, gItemX, gItemY)) {
			return;
		}

		player.endCurrentTask();

		final boolean requiresSameTile = isFiremakingItem(itemUsed);
		boolean reached = isInRange(player, gItemX, gItemY, requiresSameTile);
		if (reached) {
			handleItemOnGround(player, itemUsed, groundItem, gItemX, gItemY);
			return;
		}

		if (!player.isMoving && player.wQueueReadPtr == player.wQueueWritePtr && player.newWalkCmdSteps == 0) {
			PathFinder.getPathFinder().findRoute(player, gItemX, gItemY, true, 1, 1);
		}

		CycleEventHandler.getSingleton().addEvent(player, new CycleEvent() {
			@Override
			public void execute(CycleEventContainer container) {
				if (!GameEngine.itemHandler.itemExists(groundItem, gItemX, gItemY) || player.isDead || player.disconnected) {
					container.stop();
					return;
				}
				if (isInRange(player, gItemX, gItemY, requiresSameTile)) {
					player.stopMovement();
					handleItemOnGround(player, itemUsed, groundItem, gItemX, gItemY);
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

	private static boolean isFiremakingItem(int itemId) {
		return itemId == TINDERBOX || itemId == BLUE_FIRELIGHTER
				|| itemId == GREEN_FIRELIGHTER || itemId == RED_FIRELIGHTER;
	}

	private static boolean isInRange(Player player, int gItemX, int gItemY, boolean requiresSameTile) {
		if (requiresSameTile) {
			return player.getX() == gItemX && player.getY() == gItemY;
		}
		return player.goodDistance(player.getX(), player.getY(), gItemX, gItemY, 1)
				&& (player.getX() == gItemX && player.getY() == gItemY
				|| Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel, gItemX, gItemY, 1));
	}

	private void handleItemOnGround(Player player, int itemUsed, int groundItem, int gItemX, int gItemY) {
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
