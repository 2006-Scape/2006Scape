package com.rs2.net.packets.impl;

import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.event.impl.NpcFirstClickEvent;
import com.rs2.event.impl.NpcSecondClickEvent;
import com.rs2.event.impl.NpcThirdClickEvent;
import com.rs2.game.content.StaticNpcList;
import com.rs2.game.content.combat.CombatConstants;
import com.rs2.game.content.combat.magic.MagicData;
import com.rs2.game.content.combat.range.RangeData;
import com.rs2.game.items.DeprecatedItems;
import com.rs2.game.npcs.Npc;
import com.rs2.game.npcs.NpcData;
import com.rs2.game.npcs.NpcHandler;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

import java.util.function.Consumer;

/**
 * Click NPC
 */
public class ClickNPC implements PacketType {

	public static final int ATTACK_NPC = 72, MAGE_NPC = 131, FIRST_CLICK = 155,
			SECOND_CLICK = 17, THIRD_CLICK = 21;

	@Override
	public void processPacket(final Player player, Packet packet) {
		player.npcIndex = 0;
		player.npcClickIndex = 0;
		player.playerIndex = 0;
		player.clickNpcType = 0;
		player.getPlayerAssistant().resetFollow();
		player.getCombatAssistant().resetPlayerAttack();
		player.getPlayerAssistant().requestUpdates();
		player.endCurrentTask();
		switch (packet.getOpcode()) {

		/**
		 * Attack npc melee or range
		 **/
		case ATTACK_NPC:
			if (player.tutorialProgress == 24) {
				player.getPacketSender().chatbox(6180);
				player.getDialogueHandler()
						.chatboxText(
								"While you are fighting you will see a bar over your head. The",
								"bar shows how much health you have left. Your opponent will",
								"have one too. You will continue to attack the rat until it's dead",
								"or you do something else.",
								"Sit back and watch");
				player.getPacketSender().chatbox(6179);

			}
			if (player.tutorialProgress == 33) {
				player.getPacketSender()
						.sendMessage(
								"You can't range these chickens you have to mage them!");
				return;
			}
			if (!player.mageAllowed) {
				player.mageAllowed = true;
				player.getPacketSender().sendMessage("I can't reach that.");
				break;
			}
			player.npcIndex = packet.readUnsignedWordA();
			if (NpcHandler.npcs[player.npcIndex] == null) {
				player.npcIndex = 0;
				break;
			}
			if (NpcHandler.npcs[player.npcIndex].MaxHP == 0) {
				player.npcIndex = 0;
				break;
			}
			if (NpcHandler.npcs[player.npcIndex] == null) {
				break;
			}
			if (player.autocastId > 0) {
				player.autocasting = true;
			}
			if (!player.autocasting && player.spellId > 0) {
				player.spellId = 0;
			}
			player.faceUpdate(player.npcIndex);
			player.usingMagic = false;
			boolean usingBow = false;
			boolean usingOtherRangeWeapons = false;
			boolean usingArrows = false;
			boolean usingCross = player.playerEquipment[player.playerWeapon] == 9185;
			if (player.playerEquipment[player.playerWeapon] >= 4214
					&& player.playerEquipment[player.playerWeapon] <= 4223) {
				usingBow = true;
			}
			for (int bowId : RangeData.BOWS) {
				if (player.playerEquipment[player.playerWeapon] == bowId) {
					usingBow = true;
					for (int arrowId : RangeData.ARROWS) {
						if (player.playerEquipment[player.playerArrows] == arrowId) {
							usingArrows = true;
						}
					}
				}
			}
			for (int otherRangeId : RangeData.OTHER_RANGE_WEAPONS) {
				if (player.playerEquipment[player.playerWeapon] == otherRangeId) {
					usingOtherRangeWeapons = true;
				}
			}
			if ((usingBow || player.autocasting)
					&& NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 7)) {
				player.stopMovement();
			}

			if (usingOtherRangeWeapons
					&& NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 4)) {
				player.stopMovement();
			}
			if (!usingCross && !usingArrows && usingBow
					&& player.playerEquipment[player.playerWeapon] < 4212
					&& player.playerEquipment[player.playerWeapon] > 4223 && !usingCross) {
				player.getPacketSender().sendMessage(
						"You have run out of arrows!");
				break;
			}
			if (RangeData.correctBowAndArrows(player) < player.playerEquipment[player.playerArrows]
					&& CombatConstants.CORRECT_ARROWS
					&& usingBow
					&& !RangeData.usingCrystalBow(player)
					&& player.playerEquipment[player.playerWeapon] != 9185) {
				player.getPacketSender().sendMessage(
						"You can't use "
								+ DeprecatedItems.getItemName(
										player.playerEquipment[player.playerArrows])
										.toLowerCase()
								+ "s with a "
								+ DeprecatedItems.getItemName(
										player.playerEquipment[player.playerWeapon])
										.toLowerCase() + ".");
				player.stopMovement();
				player.getCombatAssistant().resetPlayerAttack();
				return;
			}
			if (player.playerEquipment[player.playerWeapon] == 9185
					&& !player.getCombatAssistant().properBolts()) {
				player.getPacketSender().sendMessage(
						"You must use bolts with a crossbow.");
				player.stopMovement();
				player.getCombatAssistant().resetPlayerAttack();
				return;
			}

			if (player.followPlayerId > 0) {
				player.getPlayerAssistant().resetFollow();
			}
			if (RangeData.usingHally(player) && NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 2)) {
				int npcX = NpcHandler.npcs[player.npcIndex].getX();
				int npcY = NpcHandler.npcs[player.npcIndex].getY();
				int npcSize = NpcHandler.npcs[player.npcIndex].getSize();
				int targetX = Math.max(npcX, Math.min(player.getX(), npcX + npcSize - 1));
				int targetY = Math.max(npcY, Math.min(player.getY(), npcY + npcSize - 1));
				if (!PathFinder.isProjectilePathClear(player.getX(), player.getY(), player.heightLevel, targetX, targetY)) {
					player.getPacketSender().sendMessage("I can't reach that.");
					player.stopMovement();
					player.getCombatAssistant().resetPlayerAttack();
					player.getPlayerAssistant().resetFollow();
					break;
				}
				player.stopMovement();
			} else if (!player.usingRangeWeapon && !player.usingBow && !player.usingMagic
					&& NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 1)) {
				int npcX = NpcHandler.npcs[player.npcIndex].getX();
				int npcY = NpcHandler.npcs[player.npcIndex].getY();
				int npcSize = NpcHandler.npcs[player.npcIndex].getSize();
				if (npcSize > 1 || player.getX() == npcX || player.getY() == npcY) {
					if (!Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel, npcX, npcY, npcSize)) {
						player.getPacketSender().sendMessage("I can't reach that.");
						player.stopMovement();
						player.getCombatAssistant().resetPlayerAttack();
						player.getPlayerAssistant().resetFollow();
						break;
					}
					player.stopMovement();
				}
			}
			if (player.attackTimer <= 0) {
				player.getCombatAssistant().attackNpc(player.npcIndex);
				player.attackTimer++;
			}

			break;

		/**
		 * Attack npc with magic
		 **/
		case MAGE_NPC:
			if (player.tutorialProgress == 33) {
				player.getPacketSender().chatbox(6180);
				player.getDialogueHandler()
						.chatboxText(
								"",
								"All you need to do is move on to the mainland. Just speak",
								"with Terrova and he'll teleport you to Lumbridge Castle.",
								"", "You have almost completed the tutorial!");
				player.getPacketSender().chatbox(6179);
				// c.getDialogues().sendStatement4("You have almost completed the tutorial!",
				// "All you need to do is move on to the mainland. Just speak",
				// "with Terrova and he'll teleport you to Lumbridge.", "");
				player.tutorialProgress = 34;
				player.getPacketSender().createArrow(1, 9);
			}
			if (!player.mageAllowed) {
				player.mageAllowed = true;
				player.getPacketSender().sendMessage("I can't reach that.");
				break;
			}
			// c.usingSpecial = false;
			// c.getItems().updateSpecialBar();

			player.npcIndex = packet.readSignedWordBigEndianA();
			int castingSpellId = packet.readSignedWordA();
			player.usingMagic = false;

			if (NpcHandler.npcs[player.npcIndex] == null) {
				break;
			}

			if (NpcHandler.npcs[player.npcIndex].MaxHP == 0
					|| NpcHandler.npcs[player.npcIndex].npcType == StaticNpcList.COMBAT_INSTRUCTOR) {
				player.getPacketSender().sendMessage(
						"You can't attack this npc.");
				break;
			}

			for (int i = 0; i < MagicData.MAGIC_SPELLS.length; i++) {
				if (castingSpellId == MagicData.MAGIC_SPELLS[i][0]) {
					player.spellId = i;
					player.usingMagic = true;
					break;
				}
			}

			if (player.autocasting) {
				player.autocasting = false;
			}

			if (player.usingMagic) {
				if (NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 6)) {
					player.stopMovement();
				}
				if (player.attackTimer <= 0) {
					player.getCombatAssistant().attackNpc(player.npcIndex);
					player.attackTimer++;
				}
			}

			break;

		case FIRST_CLICK:
			player.npcClickIndex = packet.readSignedWordBigEndian();
			handleNpcInteraction(player, 1, npc -> {
				player.getNpcs().firstClickNpc(player.npcType);
				player.post(new NpcFirstClickEvent(player.npcType, player.npcClickIndex));
			});
			break;

		case SECOND_CLICK:
			player.npcClickIndex = packet.readUnsignedWordBigEndianA();
			handleNpcInteraction(player, 2, npc -> {
				player.getNpcs().secondClickNpc(player.npcType);
				player.post(new NpcSecondClickEvent(player.npcType));
			});
			break;

		case THIRD_CLICK:
			player.npcClickIndex = packet.readSignedWord();
			handleNpcInteraction(player, 3, npc -> {
				player.getNpcs().thirdClickNpc(player.npcType);
				player.post(new NpcThirdClickEvent(player.npcType));
			});
			break;
		}

	}

	private void handleNpcInteraction(Player player, int clickType, Consumer<Npc> onReached) {
		if (player.npcClickIndex < 0 || player.npcClickIndex >= NpcHandler.npcs.length || NpcHandler.npcs[player.npcClickIndex] == null) {
			return;
		}
		Npc npc = NpcHandler.npcs[player.npcClickIndex];
		player.npcType = npc.npcType;

		if (Region.canReachNpc(player.getX(), player.getY(), player.heightLevel,
				npc.getX(), npc.getY(), npc.getSize())) {
			player.stopMovement();
			player.turnPlayerTo(npc.getX(), npc.getY());
			npc.facePlayer(player);
			onReached.accept(npc);
		} else {
			if (!player.isMoving && player.wQueueReadPtr == player.wQueueWritePtr && player.newWalkCmdSteps == 0) {
				PathFinder.getPathFinder().findRoute(player, npc.getX(), npc.getY(), true, npc.getSize(), npc.getSize());
			}
			player.clickNpcType = clickType;
			CycleEventHandler.getSingleton().addEvent(player, new CycleEvent() {
				@Override
				public void execute(CycleEventContainer container) {
					if (player.clickNpcType == clickType && player.npcClickIndex >= 0
							&& player.npcClickIndex < NpcHandler.npcs.length
							&& NpcHandler.npcs[player.npcClickIndex] != null) {
						Npc targetNpc = NpcHandler.npcs[player.npcClickIndex];
						if (Region.canReachNpc(player.getX(), player.getY(), player.heightLevel,
								targetNpc.getX(), targetNpc.getY(), targetNpc.getSize())) {
							player.stopMovement();
							player.turnPlayerTo(targetNpc.getX(), targetNpc.getY());
							targetNpc.facePlayer(player);
							onReached.accept(targetNpc);
							container.stop();
							return;
						}
					}
					if (player.clickNpcType != clickType) {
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
					player.clickNpcType = 0;
				}
			}, 1);
		}
	}
}
