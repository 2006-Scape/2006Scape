package com.rs2.net.packets.impl;

import com.rs2.event.impl.ItemOnNpcEvent;
import com.rs2.game.content.skills.SkillHandler;
import com.rs2.game.items.UseItem;
import com.rs2.game.npcs.NpcHandler;
import com.rs2.game.players.Player;
import com.rs2.net.Packet;
import com.rs2.net.packets.PacketType;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticItemList.*;
import static com.rs2.game.content.StaticNpcList.*;

public class ItemOnNpc implements PacketType {

	@Override
	public void processPacket(final Player player, Packet packet) {
		final int itemId = packet.readSignedWordA();
		final int i = packet.readSignedWordA();
		final int slot = packet.readSignedWordBigEndian();
		if (i < 0 || i >= NpcHandler.npcs.length || NpcHandler.npcs[i] == null) {
			return;
		}
		final int npcId = NpcHandler.npcs[i].npcType;
		SkillHandler.resetItemOnNpc(player);
		player.endCurrentTask();
		if (player.playerRights == 3) {
			player.getPacketSender().sendMessage("Item id: " + itemId + " slot: " + slot + " i: " + i);
		}
		if (player.getItemAssistant().freeSlots() < 1) {
			player.getPacketSender().sendMessage("Your inventory is full.");
			return;
		}
		if (player == null || player.disconnected || !player.getItemAssistant().playerHasItem(itemId, 1, slot) || NpcHandler.npcs[i].isDead || player.isDead || player.isTeleporting) {
			return;
		}
		if (!Region.canReachNpc(player.getX(), player.getY(), player.heightLevel,
				NpcHandler.npcs[i].getX(), NpcHandler.npcs[i].getY(), NpcHandler.npcs[i].getSize())) {
			player.getPacketSender().sendMessage("I can't reach that.");
			return;
		}
		player.stopMovement();
		player.faceNpc(i);
		player.post(new ItemOnNpcEvent(itemId,npcId, i));
		switch(npcId) {
		case TOOL_LEPRECHAUN:
			if (player.getFarmingTools().noteItem(itemId)) {
				return;
			}
			break;
			case SHEEP_43:
				NpcHandler.npcs[i].shearSheep(player, SHEARS, WOOL, 893, SHEEP_43, SHEEP, 50);
				break;
		}
		if (player.getItemAssistant().playerHasItem(COINS_995, 1) && npcId == EMILY) {
			player.getItemAssistant().deleteItem(COINS_995, 1);
			player.getDialogueHandler().sendNpcChat1("Thanks!", player.npcType, "Emily");
		}
		if (player.getItemAssistant().playerHasItem(BUCKET_OF_MILK, 1) && player.gertCat == 2 && npcId == GERTRUDES_CAT_2997) {
			player.getDialogueHandler().sendDialogues(319, npcId);
			player.getItemAssistant().deleteItem(BUCKET_OF_MILK, 1);
			player.getItemAssistant().addItem(BUCKET, 1);
			player.gertCat = 3;
		} else if (player.getItemAssistant().playerHasItem(SEASONED_SARDINE, 1) && player.gertCat == 3 && npcId == GERTRUDES_CAT_2997) {
			player.getDialogueHandler().sendDialogues(323, npcId);
			player.getItemAssistant().deleteItem(SEASONED_SARDINE, 1);
			player.gertCat = 4;
		} else if (player.getItemAssistant().playerHasItem(FLUFFS_KITTEN, 1) && player.gertCat == 5 && npcId == GERTRUDES_CAT_2997) {
			player.getItemAssistant().deleteItem(FLUFFS_KITTEN, 1);
			player.getDialogueHandler().sendDialogues(326, npcId);
		}
		UseItem.itemOnNpc(player, itemId, slot, i);
	}
}
