package com.rs2.game.globalworldobjects;

import org.apollo.cache.def.ObjectDefinition;

import com.rs2.GameEngine;
import com.rs2.game.content.music.sound.SoundList;
import com.rs2.game.objects.Objects;
import com.rs2.game.players.Player;
import com.rs2.world.ObjectManager;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticObjectList.*;

/**
 * GateHandler
 * (needs to be re written tbh)
 * @author Andrew (Mr Extremez)
 */
public class GateHandler {
	
	public int gateStatus = 0, gateTicks = 50,
		CLOSED = 0, PARTIAL_OPEN = 1, OPEN = 2;
	
	public static int getOpenGateId(int closedGateId) {
		switch (closedGateId) {
			case GATE_1551:
				return GATE_1552;
			case GATE_1553:
				return GATE_1556;
			case GATE_1557:
				return GATE_1560;
			case GATE_1558:
				return GATE_1561;
			case GATE_7049:
				return GATE_7051;
			case GATE_7050:
				return GATE_7052;
			case GATE_12986:
				return GATE_12988;
			case GATE_12987:
				return GATE_12989;
			case GATE_3725:
				return GATE_3727;
			case GATE_3726:
				return GATE_3728;
			case GATE_8810:
				return GATE_8812;
			case GATE_8811:
				return GATE_8813;
			default:
				return closedGateId;
		}
	}

	public static int getClosedGateId(int openGateId) {
		switch (openGateId) {
			case GATE_1552:
				return GATE_1551;
			case GATE_1556:
				return GATE_1553;
			case GATE_1560:
				return GATE_1557;
			case GATE_1561:
				return GATE_1558;
			case GATE_7051:
				return GATE_7049;
			case GATE_7052:
				return GATE_7050;
			case GATE_12988:
				return GATE_12986;
			case GATE_12989:
				return GATE_12987;
			case GATE_3727:
				return GATE_3725;
			case GATE_3728:
				return GATE_3726;
			case GATE_8812:
				return GATE_8810;
			case GATE_8813:
				return GATE_8811;
			default:
				return openGateId;
		}
	}

	public static boolean isOpenGate(int objectId) {
		return getClosedGateId(objectId) != objectId;
	}

	public boolean isGate(int objectId) {
		try {
			ObjectDefinition def = ObjectDefinition.lookup(objectId);
			if (def != null && def.getName() != null) {
				return def.getName().equalsIgnoreCase("gate");
			}
		} catch (Exception e) {
			return false;
		}
		return false;
	} 
	
	public void spawnGate(Player player, int objectId, int newObjectX, int newObjectY, int height, int face) {
		GameEngine.objectHandler.placeObject(new Objects(objectId, newObjectX, newObjectY, height, face, 0, 0));
	}
	
	public void openSingleGate(Player player, int objectId, int newObjectX, int newObjectY, int oldObjectX, int oldObjectY, int walkX, int walkY, int newFace, int oldFace) {
		int openId = getOpenGateId(objectId);
		int closedId = getClosedGateId(objectId);
		if (isGate(objectId) && player.getGateHandler().gateStatus == CLOSED) {
			spawnGate(player, -1, oldObjectX, oldObjectY, player.heightLevel, 0);
			Region.removeObject(closedId, oldObjectX, oldObjectY, player.heightLevel, 0, oldFace);
			spawnGate(player, openId, newObjectX, newObjectY, player.heightLevel, newFace);
			Region.addObject(openId, newObjectX, newObjectY, player.heightLevel, 0, newFace, false);
			player.getGateHandler().gateStatus = PARTIAL_OPEN;
			player.getPacketSender().sendSound(SoundList.OPEN_GATE, 100, 0);
			player.getPlayerAssistant().walkTo(walkX, walkY);
			ObjectManager.singleGateTicks(player, closedId, openId, oldObjectX, oldObjectY, newObjectX, newObjectY, player.heightLevel, oldFace, newFace, 2);
		}
	}
	
	private void openDoubleGate(Player player, int objectId, int objectId2, int newObjectX, int newObjectY, int newObjectX2, int newObjectY2, int oldObjectX, int oldObjectY, int oldObjectX2, int oldObjectY2, int newFace, int oldFace) {
		openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, newFace, newFace, oldFace);
	}
	
	private void openSpecialGate(Player player, int objectId, int objectId2, int newObjectX, int newObjectY, int newObjectX2, int newObjectY2, int oldObjectX, int oldObjectY, int oldObjectX2, int oldObjectY2, int newFace, int newFace2, int oldFace) {
		int openId1 = getOpenGateId(objectId);
		int openId2 = getOpenGateId(objectId2);
		int closedId1 = getClosedGateId(objectId);
		int closedId2 = getClosedGateId(objectId2);
		boolean isOpen = player.getGateHandler().gateStatus == OPEN || isOpenGate(player.objectId) || isOpenGate(objectId);
		if (isGate(objectId) && isGate(objectId2) && !isOpen) {
			spawnGate(player, -1, oldObjectX, oldObjectY, player.heightLevel, 0);
			spawnGate(player, -1, oldObjectX2, oldObjectY2, player.heightLevel, 0);
			Region.removeObject(closedId1, oldObjectX, oldObjectY, player.heightLevel, 0, oldFace);
			Region.removeObject(closedId2, oldObjectX2, oldObjectY2, player.heightLevel, 0, oldFace);

			spawnGate(player, openId1, newObjectX, newObjectY, player.heightLevel, newFace);
			Region.addObject(openId1, newObjectX, newObjectY, player.heightLevel, 0, newFace, false);
			player.getGateHandler().gateStatus = PARTIAL_OPEN;
			spawnGate(player, openId2, newObjectX2, newObjectY2, player.heightLevel, newFace2);
			Region.addObject(openId2, newObjectX2, newObjectY2, player.heightLevel, 0, newFace2, false);
			player.getGateHandler().gateStatus = OPEN;
			player.getPacketSender().sendSound(SoundList.OPEN_GATE, 100, 0);
			ObjectManager.doubleGateTicks(player, closedId1, closedId2, openId1, openId2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, newObjectX, newObjectY, newObjectX2, newObjectY2, player.heightLevel, oldFace, newFace, newFace2, player.getGateHandler().gateTicks);
		} else if (isGate(objectId) && isGate(objectId2) && isOpen) {
			spawnGate(player, -1, newObjectX, newObjectY, player.heightLevel, 0);
			spawnGate(player, -1, newObjectX2, newObjectY2, player.heightLevel, 0);
			Region.removeObject(openId1, newObjectX, newObjectY, player.heightLevel, 0, newFace);
			Region.removeObject(openId2, newObjectX2, newObjectY2, player.heightLevel, 0, newFace2);

			spawnGate(player, closedId1, oldObjectX, oldObjectY, player.heightLevel, oldFace);
			spawnGate(player, closedId2, oldObjectX2, oldObjectY2, player.heightLevel, oldFace);
			Region.addObject(closedId1, oldObjectX, oldObjectY, player.heightLevel, 0, oldFace, false);
			Region.addObject(closedId2, oldObjectX2, oldObjectY2, player.heightLevel, 0, oldFace, false);

			player.getGateHandler().gateStatus = CLOSED;
			player.getPacketSender().sendSound(SoundList.OPEN_GATE, 100, 0);
		}
	}
	
	public void openMetalGateWalk(Player player, int objectId, int objectId2, int newObjectX, int newObjectY, int newObjectX2, int newObjectY2, int oldObjectX, int oldObjectY, int oldObjectX2, int oldObjectY2, int walkX, int walkY, int newFace, int newFace2, int oldFace) {
		int openId1 = getOpenGateId(objectId);
		int openId2 = getOpenGateId(objectId2);
		int closedId1 = getClosedGateId(objectId);
		int closedId2 = getClosedGateId(objectId2);
		if (isGate(objectId) && isGate(objectId2) && player.getGateHandler().gateStatus == CLOSED) {
			spawnGate(player, -1, oldObjectX, oldObjectY, player.heightLevel, 0);
			spawnGate(player, -1, oldObjectX2, oldObjectY2, player.heightLevel, 0);
			Region.removeObject(closedId1, oldObjectX, oldObjectY, player.heightLevel, 0, oldFace);
			Region.removeObject(closedId2, oldObjectX2, oldObjectY2, player.heightLevel, 0, oldFace);

			spawnGate(player, openId1, newObjectX, newObjectY, player.heightLevel, newFace);
			Region.addObject(openId1, newObjectX, newObjectY, player.heightLevel, 0, newFace, false);
			player.getGateHandler().gateStatus = PARTIAL_OPEN;
			spawnGate(player, openId2, newObjectX2, newObjectY2, player.heightLevel, newFace2);
			Region.addObject(openId2, newObjectX2, newObjectY2, player.heightLevel, 0, newFace2, false);
			player.getGateHandler().gateStatus = OPEN;
			player.getPacketSender().sendSound(SoundList.OPEN_GATE, 100, 0);
			player.getPlayerAssistant().walkTo(walkX, walkY);
			ObjectManager.doubleGateTicks(player, closedId1, closedId2, openId1, openId2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, newObjectX, newObjectY, newObjectX2, newObjectY2, player.heightLevel, oldFace, newFace, newFace2, 2);
		}
	}
	
	public void handleWoodenGate(Player player, int objectId, int objectId2, int newObjectX, int newObjectY, int newObjectX2, int newObjectY2, int oldObjectX, int oldObjectY, int oldObjectX2, int oldObjectY2, int type) {
		switch (type) {
			/**
			 * X Gate 1
			 */
			case 0:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 2, 3);
			break;
			/**
			 * Y Gate 1
			 */ 
			case 1:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 3, 0);
			break;
			/**
			 * X Gate 2
			 */
			case 2:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 0, 1);
			break;
			/**
			* Y Gate 2
			*/ 
			case 3:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 1, 0);
			break;
			/**
			 * X Gate 3
			 */
			case 4:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 0, 3);
			break;
			/**
			* Y Gate 3
			*/ 
			case 5:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 1, 2);
			break;
			/**
			 * X Gate 4
			 */
			case 6:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 2, 1);
			break;
			/**
			* Y Gate 4
			*/ 
			case 7:
				openDoubleGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 3, 2);
			break;
		}
	}
	
	public void handleMetalGate(Player player, int objectId, int objectId2, int newObjectX, int newObjectY, int newObjectX2, int newObjectY2, int oldObjectX, int oldObjectY, int oldObjectX2, int oldObjectY2, int type) {
		switch (type) {
			/**
			 * X Gate 1
			 */
			case 0:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 2, 0, 3);
			break;
			/**
			 * Y Gate 1
			 */
			case 1:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 1, 3, 0);
			break;
			/**
			 * X Gate 2
			 */
			case 2:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 0, 2, 3);
			break;
			/**
			 * Y Gate 2
			 */
			case 3:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 3, 1, 0);
			break;
			/**
			 * X Gate 3
			 */
			case 4:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 2, 0, 1);
			break;
			/**
			 * Y Gate 3
			 */
			case 5:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 3, 1, 2);
			break;
			/**
			 * X Gate 4
			 */
			case 6:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 0, 2, 1);
			break;
			/**
			 * Y Gate 4
			 */
			case 7:
				openSpecialGate(player, objectId, objectId2, newObjectX, newObjectY, newObjectX2, newObjectY2, oldObjectX, oldObjectY, oldObjectX2, oldObjectY2, 1, 3, 2);
			break;
		}
	}

}
