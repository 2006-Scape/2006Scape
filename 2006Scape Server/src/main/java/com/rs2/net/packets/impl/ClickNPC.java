package com.rs2.net.packets.impl;

import com.rs2.event.impl.NpcAttackEvent;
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
import com.rs2.game.npcs.NpcInteraction;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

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
			NpcAttackEvent attackEvent = new NpcAttackEvent(false);
			player.post(attackEvent);
			if (attackEvent.isCancelled()) {
				return;
			}
			if (!player.mageAllowed) {
				player.mageAllowed = true;
				player.getPacketSender().sendMessage("I can't reach that.");
				break;
			}
			player.npcIndex = packet.readUnsignedWordA();
			if (player.npcIndex < 0 || player.npcIndex >= NpcHandler.npcs.length || NpcHandler.npcs[player.npcIndex] == null) {
				player.npcIndex = 0;
				break;
			}
			if (NpcHandler.npcs[player.npcIndex].MaxHP == 0) {
				player.npcIndex = 0;
				break;
			}
			if (player.autocastId >= 0) {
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
			if (RangeData.usingCrystalBow(player)) {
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
			if (player.isUsingProjectileCombat() && isInProjectileRangeWithLos(player)) {
				player.stopMovement();
			}
			if (!usingCross && !usingArrows && usingBow && !RangeData.usingCrystalBow(player)) {
				player.getPacketSender().sendMessage(
						"You have run out of arrows!");
				break;
			}
			if (RangeData.correctBowAndArrows(player) < RangeData.getBaseArrowId(player.playerEquipment[player.playerArrows])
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
			player.followNpcId = player.npcIndex;
			if (RangeData.usingHally(player) && NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 2)) {
				int npcX = NpcHandler.npcs[player.npcIndex].getX();
				int npcY = NpcHandler.npcs[player.npcIndex].getY();
				int npcSize = NpcHandler.npcs[player.npcIndex].getSize();
				if (Region.canReachHalberd(player.getX(), player.getY(), player.heightLevel, npcX, npcY, npcSize)) {
					player.stopMovement();
				}
			} else if (player.isMeleeCombat()
					&& NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), 1)) {
				int npcX = NpcHandler.npcs[player.npcIndex].getX();
				int npcY = NpcHandler.npcs[player.npcIndex].getY();
				int npcSize = NpcHandler.npcs[player.npcIndex].getSize();
				if (Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel, npcX, npcY, npcSize)) {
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

			if (player.npcIndex < 0 || player.npcIndex >= NpcHandler.npcs.length || NpcHandler.npcs[player.npcIndex] == null) {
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
				NpcAttackEvent mageAttackEvent = new NpcAttackEvent(true);
				player.post(mageAttackEvent);
				if (mageAttackEvent.isCancelled()) {
					return;
				}
				if (isInProjectileRangeWithLos(player)) {
					player.stopMovement();
				}
				if (player.followPlayerId > 0) {
					player.getPlayerAssistant().resetFollow();
				}
				player.followNpcId = player.npcIndex;
				if (player.attackTimer <= 0) {
					player.getCombatAssistant().attackNpc(player.npcIndex);
					player.attackTimer++;
				}
			}

			break;

		case FIRST_CLICK:
			player.npcClickIndex = packet.readSignedWordBigEndian();
			NpcInteraction.handle(player, 1, npc -> {
				NpcFirstClickEvent firstClickEvent = new NpcFirstClickEvent(player.npcType, npc.npcId);
				player.post(firstClickEvent);
				if (!firstClickEvent.isCancelled()) {
					player.getNpcs().firstClickNpc(player.npcType);
				}
			});
			break;

		case SECOND_CLICK:
			player.npcClickIndex = packet.readUnsignedWordBigEndianA();
			NpcInteraction.handle(player, 2, npc -> {
				NpcSecondClickEvent secondClickEvent = new NpcSecondClickEvent(player.npcType);
				player.post(secondClickEvent);
				if (!secondClickEvent.isCancelled()) {
					player.getNpcs().secondClickNpc(player.npcType);
				}
			});
			break;

		case THIRD_CLICK:
			player.npcClickIndex = packet.readSignedWord();
			NpcInteraction.handle(player, 3, npc -> {
				NpcThirdClickEvent thirdClickEvent = new NpcThirdClickEvent(player.npcType);
				player.post(thirdClickEvent);
				if (!thirdClickEvent.isCancelled()) {
					player.getNpcs().thirdClickNpc(player.npcType);
				}
			});
			break;
		}

	}

	private static boolean isInProjectileRangeWithLos(Player player) {
		Npc npc = NpcHandler.npcs[player.npcIndex];
		if (npc == null) {
			return false;
		}
		int targetX = Math.max(npc.getX(), Math.min(player.getX(), npc.getX() + npc.getSize() - 1));
		int targetY = Math.max(npc.getY(), Math.min(player.getY(), npc.getY() + npc.getSize() - 1));
		return NpcData.goodDistanceNpc(player.npcIndex, player.getX(), player.getY(), player.getAttackDistance())
				&& PathFinder.isProjectilePathClear(player.getX(), player.getY(), player.heightLevel, targetX, targetY);
	}

}
