package com.rs2.net.packets.impl;

import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.game.content.skills.crafting.OrbCharging;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticObjectList.*;

public class MagicOnObject implements PacketType {

	@Override
	public void processPacket(final Player player, Packet packet) {
		final int x = packet.readSignedWordBigEndian();
		final int magicId = packet.readUnsignedWord();
		final int y = packet.readUnsignedWordA();
		final int objectId = packet.readSignedWordBigEndian();

		player.endCurrentTask();
		if (!Region.objectExists(objectId, x, y, player.heightLevel)) {
			return;
		}

		boolean reached = player.goodDistance(player.getX(), player.getY(), x, y, 4)
				&& PathFinder.isProjectilePathClear(player.getX(), player.getY(), player.heightLevel, x, y);
		if (reached) {
			chargeOrb(player, magicId, objectId, x, y);
			return;
		}

		if (!player.isMoving && player.wQueueReadPtr == player.wQueueWritePtr && player.newWalkCmdSteps == 0) {
			PathFinder.getPathFinder().findRoute(player, x, y, true, 2, 2);
		}

		CycleEventHandler.getSingleton().addEvent(player, new CycleEvent() {
			@Override
			public void execute(CycleEventContainer container) {
				if (player.isDead || player.disconnected) {
					container.stop();
					return;
				}
				if (player.goodDistance(player.getX(), player.getY(), x, y, 4)
						&& PathFinder.isProjectilePathClear(player.getX(), player.getY(), player.heightLevel, x, y)) {
					player.stopMovement();
					chargeOrb(player, magicId, objectId, x, y);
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

	private void chargeOrb(Player player, int magicId, int objectId, int x, int y) {
		player.turnPlayerTo(x, y);
		switch (objectId) {
		case OBELISK_OF_FIRE:
		case OBELISK_OF_AIR:
		case OBELISK_OF_WATER:
		case OBELISK_OF_EARTH:
			OrbCharging.chargeOrbs(player, magicId, objectId);
			break;
		}
	}

}
