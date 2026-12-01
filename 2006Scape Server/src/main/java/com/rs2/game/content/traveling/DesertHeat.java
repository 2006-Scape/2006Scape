package com.rs2.game.content.traveling;

import com.rs2.Constants;
import com.rs2.game.content.StaticItemList;
import com.rs2.game.items.ItemConstants;
import com.rs2.game.players.Player;
import com.rs2.util.Misc;
import com.rs2.world.Boundary;

/**
 * Aug 12, 2017 : 1:51:21 AM
 * DesertHeat.java
 * @author Andrew (Mr Extremez)
 */
public class DesertHeat {

	/**
	 * Waterskin animation
	 */
	private static final int ANIMATION = 829;
	/**
	 * Time player has if they don't have protection (90 seconds)
	 */
	private static final int REGULAR_TIMER = 90000;
	/**
	 * Waterskins before and after, ordered from lowest to highest dose
	 */
	private static final int[][] WATERSKINS = {
			{StaticItemList.WATERSKIN0, StaticItemList.WATERSKIN1},
			{StaticItemList.WATERSKIN1, StaticItemList.WATERSKIN2},
			{StaticItemList.WATERSKIN2, StaticItemList.WATERSKIN3},
			{StaticItemList.WATERSKIN3, StaticItemList.WATERSKIN4}
	};
	/**
	 * Desert clothes
	 */
	private static final int[][] CLOTHES = {
			{1833, ItemConstants.CHEST}, {1835, ItemConstants.LEGS}, {1837, ItemConstants.FEET}
		};
	
	private static void doDamage(Player player) {
		int damage = 1 + Misc.random(9);
		player.getPacketSender().sendMessage("You should get a waterskin for any traveling in the desert.");
		player.handleHitMask(damage);
		player.dealDamage(damage);
		player.getPlayerAssistant().refreshSkill(Constants.HITPOINTS);
	}
	
	private static int getClothes(Player player) {
		int temp = 0;
	    for (int element[] : CLOTHES) {
			if (player.playerEquipment[element[1]] == element[0]) {
				temp += 1;
			}
		}
		return temp;
	}
	
	private static int getTimer(Player player) {
		/**
		 * 10 secs extra for each desert clothing item
		 */
		int heat = 10000 * getClothes(player);
		return REGULAR_TIMER + heat;
	}

	private static boolean preventHeat(Player player) {
		return (Boundary.isIn(player, Boundary.NO_HEAT));
	}

	public static void callHeat(final Player player) {
		if (!Boundary.isIn(player, Boundary.DESERT)
			|| player.heightLevel != 0
			|| preventHeat(player)) {
			player.lastDesert = 0;
			return;
		}
		if (player.playerLevel[Constants.HITPOINTS] <= 0 || player.isDead || player.disconnected) {
			return;
		}
		long now = System.currentTimeMillis();
		if (player.lastDesert == 0) {
			player.lastDesert = now;
			return;
		}
		if (now - player.lastDesert >= getTimer(player)) {
			player.lastDesert = now;
			if (!checkWaterskin(player)) {
				doDamage(player);
			}
		}
	}
	
	public static boolean checkWaterskin(final Player player) {
		for (int[] skin : WATERSKINS) {
			if (player.getItemAssistant().playerHasItem(skin[1])) {
				player.getItemAssistant().deleteItem(skin[1], 1);
				player.getItemAssistant().addItem(skin[0], 1);
				player.startAnimation(ANIMATION);
				return true;
			}
		}
		return false;
	}
	
	public static void showWarning(Player player) {
		for (int i = 8144; i < 8196; i++) {
			player.getPacketSender().sendString("", i);
		}
		for (int i = 12174; i < (12174 + 50); i++) {
			player.getPacketSender().sendString( "", i);
		}
		for (int i = 14945; i < (14945 + 100); i++) {
			player.getPacketSender().sendString("", i);
		}
		player.getPacketSender().sendString("@dre@DESERT WARNING", 8144);
		player.getPacketSender().sendString("", 8145);
		player.getPacketSender().sendString("The intense heat of the desert reduces your health.", 8147);
		player.getPacketSender().sendString("Bring 2-5 waterskins to avoid receiving any damage.", 8148);
		player.getPacketSender().sendString("", 8149);
		player.getPacketSender().sendString("Wearing desert robes will not prevent the damage, but", 8150);
		player.getPacketSender().sendString("will reduce it significantly.", 8151);
		player.getPacketSender().sendString("", 8152);
		player.getPacketSender().sendString("The waterskins however need to be re-filled. Bring a", 8153);
		player.getPacketSender().sendString("knife and cut healthy cacti to re-fill the waterskins.", 8154);
		player.getPacketSender().sendString("@red@Any water vessels will evaporate, such as jug of water.", 8155);
		player.getPacketSender().showInterface(8134);
	}
}
