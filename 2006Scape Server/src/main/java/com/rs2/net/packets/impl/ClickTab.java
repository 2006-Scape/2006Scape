package com.rs2.net.packets.impl;

import com.rs2.event.impl.TabClickEvent;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;

public class ClickTab implements PacketType {

	@Override
	public void processPacket(final Player player, Packet packet) {
		player.post(new TabClickEvent(packet.getLength()));
	}

}
