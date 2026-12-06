package com.rs2.net.packets.impl;

import com.rs2.Constants;
import com.rs2.game.content.skills.SkillHandler;
import com.rs2.game.content.skills.cooking.Cooking;
import com.rs2.game.content.skills.core.Fishing;
import com.rs2.game.content.skills.smithing.Smelting;
import com.rs2.game.items.ItemConstants;
import com.rs2.game.items.impl.Greegree;
import com.rs2.game.items.impl.Greegree.MonkeyData;
import com.rs2.game.players.Client;
import com.rs2.game.players.Player;
import com.rs2.game.players.PlayerHandler;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;

/**
 * Walking packet
 **/
public class Walking implements PacketType {

	private void diagnose(Player player, String reason) {
        System.out.println("[Scapegod walk] " + reason + " at " + player.getX() + "," + player.getY() + " tutorial=" + player.tutorialProgress + " canWalk=" + player.canWalkTutorial);
        player.getPacketSender().sendMessage("Walking blocked: " + reason + " (tutorial " + player.tutorialProgress + ")");
    }

	@Override
	public void processPacket(Player player, Packet packet) {
		player.getDueling().checkDuelWalk();
		if (player.playerIsBusy()) {
			player.playerIsBusy = false;
		}	
		if (MonkeyData.isWearingGreegree(player) && !Greegree.canWear(player)) {
			Greegree.resetAnimations(player);
			player.getItemAssistant().removeItem(ItemConstants.WEAPON);
		}
		if (player.canChangeAppearance) {
			if (player.tutorialProgress < 36) {
				diagnose(player, "appearance customization required");
				return;
			}
			// Completed tutorial characters must not retain an abandoned appearance lock.
			player.canChangeAppearance = false;
			player.getPacketSender().closeAllWindows();
			player.getPacketSender().sendMessage("Appearance movement lock cleared.");
		}
		if (player.getCannon().settingUp) {
			diagnose(player, "cannon setup");
			return;
		}
		if (player.isTeleporting) {
			player.isTeleporting = false;
		}
		if (player.playerSkilling[Constants.FISHING]) {// fishing
			Fishing.resetFishing(player);
		}
		if (player.playerIsCooking) {// cooking
			Cooking.setCooking(player, false);
		}
		if (player.playerSkilling[Constants.SMITHING]) {// smelting
			Smelting.resetSmelting(player);
		}
		if (player.playerStun) {
			diagnose(player, "stunned");
			return;
		}
		if (player.stopPlayer) {
			diagnose(player, "movement locked");
			return;
		}
		if (player.isFiremaking) {
			player.isFiremaking = false;
		}
		if (player.stopPlayerPacket) {
			diagnose(player, "packet movement locked");
			return;
		}
		if (player.inTrade) {
			player.inTrade = false;
			player.getTrading().declineTrade(true);
		}
		boolean onTutorial = Constants.TUTORIAL_ISLAND && player.tutorialProgress < 36;
		if (!onTutorial || player.isSmithing) {
			player.getPacketSender().closeAllWindows();
		}
		player.getDialogueHandler().endDialogue();
		if (player.isSmithing) {
			player.isSmithing = false;
		}
		SkillHandler.resetSkills(player);
		if (player.closeTutorialInterface == false && player.tutorialProgress == 36) {
			player.getDialogueHandler().sendDialogues(3116, player.npcType);
		}
		if (player.gliderOpen) {
			player.gliderOpen = false;
		}
		if (player.isBanking) {
			player.isBanking = false;
		}
		if (Constants.TUTORIAL_ISLAND && player.canWalkTutorial == false && player.tutorialProgress < 36) {
			diagnose(player, "tutorial movement locked");
			return;
		}
		if (player.followPlayerId > 0 || player.followNpcId > 0) {
			player.getPlayerAssistant().resetFollow();
		}
		if (player.getPlayerAction().checkWalking() == false) {
			diagnose(player, "active action prevents walking");
			return;
		}
		if (packet.getOpcode() == 248 || packet.getOpcode() == 164) {
			player.faceUpdate(0);
			player.npcIndex = 0;
			player.playerIndex = 0;
			player.walkingToItem = false;
			if (player.clickObjectType > 0) {
				player.clickObjectType = 0;
			} else if (player.clickNpcType > 0) {
				player.clickNpcType = 0;
			}
		}

		if (player.duelRule[1] && player.duelStatus == 5) {
			if (PlayerHandler.players[player.duelingWith] != null) {
				if (!player.goodDistance(player.getX(), player.getY(),
						PlayerHandler.players[player.duelingWith].getX(),
						PlayerHandler.players[player.duelingWith].getY(), 1)
						|| player.attackTimer == 0) {
					player.getPacketSender().sendMessage(
							"Walking has been disabled in this duel!");
				}
			}
			player.playerIndex = 0;
			return;
		}


		if (player.freezeTimer > 0) {
			if (PlayerHandler.players[player.playerIndex] != null) {
				if (player.goodDistance(player.getX(), player.getY(),
						PlayerHandler.players[player.playerIndex].getX(),
						PlayerHandler.players[player.playerIndex].getY(), 1)
						&& packet.getOpcode() != 98) {
					player.playerIndex = 0;
					return;
				}
			}
			if (packet.getOpcode() != 98) {
				player.getPacketSender().sendMessage("A magical force stops you from moving.");
				player.playerIndex = 0;
			}
			return;
		}

		if (System.currentTimeMillis() - player.lastSpear < 4000) {
			player.getPacketSender().sendMessage("You have been stunned.");
			player.playerIndex = 0;
			return;
		}

		if (packet.getOpcode() == 98) {
			player.mageAllowed = true;
		}

		if (!player.wildernessWarning && player.wildLevel > 0) {
			player.resetWalkingQueue();
			player.wildernessWarning = true;
			player.getPacketSender().sendString("WARNING!", 6940);
			player.getPacketSender().showInterface(1908);
		}
		if (player.openDuel && player.duelStatus <= 3) {
			Client o = (Client) PlayerHandler.players[player.duelingWith];
			if (o != null) {
				o.getDueling().declineDuel();
			}
			player.getDueling().declineDuel();
		}
		if ((player.duelStatus >= 1 && player.duelStatus <= 4) || player.duelStatus == 6) {
			if (player.duelStatus == 6) {
				player.getDueling().claimStakedItems();
			}
			return;
		}

		if (player.respawnTimer > 3) {
			return;
		}

		if (player.wearId == 6583 || player.wearId == 7927) {
			player.getPlayerAssistant().unMorphPlayer();
			player.getPacketSender().sendMessage("You Can't Move While Being Morphed");
		}

		player.endCurrentTask();
		int packetSize = packet.getLength();
		if (packet.getOpcode() == 248) {
			packetSize -= 14;
		}

		player.newWalkCmdSteps = (packetSize - 5) / 2;
		if (++player.newWalkCmdSteps > player.walkingQueueSize) {
			player.newWalkCmdSteps = 0;
			return;
		}

		player.getNewWalkCmdX()[0] = player.getNewWalkCmdY()[0] = 0;

		int firstStepX, firstStepY;
		int realX = 0;
		int realY = 0;

		if (player.clickToTele) {
			firstStepX = packet.readSignedWordBigEndianA();
		} else {
			realX = packet.readSignedWordBigEndianA();
			firstStepX = realX - player.getMapRegionX() * 8;
		}
		for (int i = 1; i < player.newWalkCmdSteps; i++) {
			player.getNewWalkCmdX()[i] = packet.readSignedByte();
			player.getNewWalkCmdY()[i] = packet.readSignedByte();
		}

		if (player.clickToTele) {
			firstStepY = packet.readSignedWordBigEndian();
		} else {
			realY = packet.readSignedWordBigEndian();
			firstStepY = realY - player.getMapRegionY() * 8;
		}

		if (!player.clickToTele) {
			if (player.distanceToPoint(realX, realY) > 30) {
				diagnose(player, "destination too far");
			return;
			}
		}

		System.out.println("[Scapegod walk] queued destination " + realX + "," + realY + " from " + player.getX() + "," + player.getY());
		player.setNewWalkCmdIsRunning(packet.readSignedByteC() == 1 && player.playerEnergy > 0);
		for (int i1 = 0; i1 < player.newWalkCmdSteps; i1++) {
			if (player.clickToTele)
				player.getPlayerAssistant().movePlayer(player.getNewWalkCmdX()[i1] + firstStepX, player.getNewWalkCmdY()[i1] + firstStepY, player.heightLevel);
			player.getNewWalkCmdX()[i1] += firstStepX;
			player.getNewWalkCmdY()[i1] += firstStepY;
		}
	}

}
