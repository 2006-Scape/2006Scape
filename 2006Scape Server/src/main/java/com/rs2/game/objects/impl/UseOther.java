package com.rs2.game.objects.impl;

import com.rs2.game.players.Player;

public class UseOther {


	public static void useUp(final Player player, final int objectId) {
		if (System.currentTimeMillis() - player.climbDelay < 1200 || player.absY < 6400) {
			return;
		}
		player.climbDelay = System.currentTimeMillis();
		player.stopPlayerPacket = true;
		player.startAnimation(828);
		player.getPacketSender().closeAllWindows();
		player.teleportToX = player.absX;
		player.teleportToY = player.absY - 6400;
		player.getPacketSender().sendMessage("You climb up.");
		player.stopPlayerPacket = false;
	}

	public static void useDown(final Player player, final int objectId) {
		if (player.objectX == 2647 && player.objectY == 3657 || player.objectX == 2650 && player.objectY == 3661) {
			player.getPacketSender().sendMessage("This trapdoor is currently disabled.");
			return;
		}
		if (System.currentTimeMillis() - player.climbDelay < 1200 || player.absY >= 6400) {
			return;
		}
		player.climbDelay = System.currentTimeMillis();
		player.stopMovement();
		player.startAnimation(827);
		player.getPacketSender().closeAllWindows();
		player.teleportToX = player.absX;
		player.teleportToY = player.absY + 6400;
		player.getPacketSender().sendMessage("You climb down.");
	}
}
