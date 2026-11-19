package com.rs2.net.packets.impl;

import com.rs2.game.content.skills.crafting.OrbCharging;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticObjectList.*;

public class MagicOnObject implements PacketType {

	@Override
	public void processPacket(Player player, Packet packet) {
		int x = packet.readSignedWordBigEndian();
		int magicId = packet.readUnsignedWord();
		int y = packet.readUnsignedWordA();
		int objectId = packet.readSignedWordBigEndian();

		player.endCurrentTask();
		if (!Region.objectExists(objectId, x, y, player.heightLevel)) {
			return;
		}
		if (!player.goodDistance(player.getX(), player.getY(), x, y, 4)) {
			player.getPacketSender().sendMessage("I can't reach that.");
			return;
		}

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
