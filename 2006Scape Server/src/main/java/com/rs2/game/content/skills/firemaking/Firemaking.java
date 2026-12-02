package com.rs2.game.content.skills.firemaking;

import com.rs2.Constants;
import com.rs2.GameEngine;
import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.game.content.music.sound.SoundList;
import com.rs2.game.content.skills.SkillHandler;
import com.rs2.game.content.skills.cooking.Cooking;
import com.rs2.game.items.DeprecatedItems;
import com.rs2.game.objects.Object;
import com.rs2.game.players.Player;
import com.rs2.util.Misc;
import com.rs2.world.Boundary;
import com.rs2.world.clip.Region;

public class Firemaking {
	
	public static void stopFiremaking(Player c) {
		c.startAnimation(65535);
		SkillHandler.lastSkillingAction = System.currentTimeMillis();
		c.isFiremaking = false;
		Cooking.setCooking(c, false);
		c.logLit = false;
	}
	
	private static boolean isFiremakingItem(int itemId) {
		return itemId == 590 || itemId == 7329 || itemId == 7330 || itemId == 7331;
	}

	private static boolean isTileBlocked(int x, int y, int height) {
		return GameEngine.objectManager.getObject(x, y, height) != null
				|| GameEngine.objectHandler.objectExists(x, y, height) != null
				|| Region.hasSceneryObject(x, y, height)
				|| (Region.getClipping(x, y, height) & 0x1280100) != 0;
	}

	/**
	 * Authentic RS2 per-attempt firemaking roll scaled by Firemaking level vs log tier.
	 */
	private static boolean canLightLog(int level, LogData log) {
		int low;
		int high;
		switch (log) {
			case OAK:
				low = 50;
				high = 380;
				break;
			case WILLOW:
				low = 40;
				high = 300;
				break;
			case TEAK:
				low = 35;
				high = 280;
				break;
			case ARCTIC_PINE:
				low = 32;
				high = 260;
				break;
			case MAPLE:
				low = 30;
				high = 250;
				break;
			case MAHOGANY:
				low = 28;
				high = 235;
				break;
			case EUCALYPTUS:
				low = 24;
				high = 215;
				break;
			case YEW:
				low = 22;
				high = 200;
				break;
			case MAGIC:
				low = 18;
				high = 175;
				break;
			case LOG:
			case ACHEY:
			case RED:
			case BLUE:
			case RED2:
			default:
				low = 65;
				high = 513;
				break;
		}
		int clampedLevel = Math.max(1, Math.min(99, level));
		double chance = (low * (99 - clampedLevel) + high * (clampedLevel - 1)) / 98.0;
		return Misc.random(255) < chance;
	}

	public static void attemptFire(final Player c, final int itemUsed, final int usedWith, final int x, final int y, final boolean groundObject) {
		if (c.pickedUpFiremakingLog) {
			c.getPacketSender().sendMessage("You can't do that!");
			c.pickedUpFiremakingLog = false;
			return;
		}
		if (c.isFiremaking) {
			return;
		}
		if (!SkillHandler.FIREMAKING) {
			c.getPacketSender().sendMessage("This skill is currently disabled.");
			return;
		}
		final int logId;
		final int firemakingItem;
		if (isFiremakingItem(usedWith)) {
			firemakingItem = usedWith;
			logId = itemUsed;
		} else if (isFiremakingItem(itemUsed)) {
			firemakingItem = itemUsed;
			logId = usedWith;
		} else {
			return;
		}
		for (final LogData l : LogData.values()) {
			if (logId == l.getLogId()) {
				if (firemakingItem != 590 && logId != 1511) {
					c.getPacketSender().sendMessage("Nothing interesting happens.");
					return;
				}
				if (c.playerLevel[Constants.FIREMAKING] < l.getLevel()) {
					c.getPacketSender().sendMessage("You need a firemaking level of " + l.getLevel() + " to light " + DeprecatedItems.getItemName(logId));
					return;
				}
				if (Boundary.isIn(c, Boundary.BANK_AREA) || Boundary.isIn(c, Boundary.LUMB_BUILDING) || Boundary.isIn(c, Boundary.DRAYNOR_BUILDING)) {
					c.getPacketSender().sendMessage("You cannot light a fire here.");
					return;
				}
				if (Boundary.isIn(c, Boundary.DWARF_NO_FIREMAKING)) {
					c.getPacketSender().sendMessage("The dwarves won't be happy if you light a fire here.");
					return;
				}
				if (isTileBlocked(x, y, c.heightLevel)) {
					c.getPacketSender().sendMessage("You cannot light a fire here.");
					return;
				}
				c.isFiremaking = true;
				c.logLit = false;
				boolean notInstant = System.currentTimeMillis() - SkillHandler.lastSkillingAction > 2500;
				int cycle = notInstant ? 3 : 2;
				if (notInstant) {
					c.getPacketSender().sendMessage("You attempt to light the logs.");
					c.getPacketSender().sendSound(SoundList.FIRE_LIGHT, 100, 0);
					if (c.tutorialProgress == 4) {
						c.getPacketSender().chatbox(6180);
						c.getDialogueHandler().chatboxText("", "Your character is now attempting to light the fire.", "This should only take a few seconds.", "", "Please wait");
						c.getPacketSender().chatbox(6179);
					}
					if (!groundObject) {
						c.getItemAssistant().deleteItem(logId, c.getItemAssistant().getItemSlot(logId), 1);
						GameEngine.itemHandler.createGroundItem(c, logId, c.absX, c.absY, 1, c.playerId);
					}
				} else {
					if (!groundObject) {
						c.getItemAssistant().deleteItem(logId, c.getItemAssistant().getItemSlot(logId), 1);
						GameEngine.itemHandler.createGroundItem(c, logId, c.absX, c.absY, 1, c.playerId);
					}
				}
				
				c.startAnimation(733);
				c.stopFiremaking = false;
				CycleEventHandler.getSingleton().addEvent(c, new CycleEvent() {

					@Override
					public void execute(CycleEventContainer container) {
						if (c.stopFiremaking) {
							c.stopFiremaking = false;
							container.stop();
							return;
						}
						if (c.isWoodcutting || c.playerIsFletching || c.isFletching) {
							container.stop();
							return;
						}
						if (c.isFiremaking) {
							if (isTileBlocked(x, y, c.heightLevel)) {
								c.getPacketSender().sendMessage("You cannot light a fire here.");
								container.stop();
								return;
							}
							if (!canLightLog(c.playerLevel[Constants.FIREMAKING], l)) {
								c.startAnimation(733);
								c.getPacketSender().sendSound(SoundList.FIRE_LIGHT, 100, 0);
								container.setTick(3);
								return;
							}
							int[] dir = { 0, 0 };
							if (Region.getClipping(x - 1, y, c.heightLevel, -1, 0)) {
								dir[0] = -1;
							} else if (Region.getClipping(x + 1, y, c.heightLevel, 1, 0)) {
								dir[0] = 1;
							} else if (Region.getClipping(x, y - 1, c.heightLevel, 0, -1)) {
								dir[1] = -1;
							} else if (Region.getClipping(x, y + 1, c.heightLevel, 0, 1)) {
								dir[1] = 1;
							}
							GameEngine.itemHandler.removeGroundItem(c, logId, x, y, false);
							c.getPacketSender().sendSound(SoundList.FIRE_SUCCESSFUL, 100, 0);
							final int fireId;
							if (firemakingItem == 7331)
								fireId = 11406;
							else if (firemakingItem == 7330)
								fireId = 11405;
							else if (firemakingItem == 7329)
								fireId = 11404;
							else
								fireId = 2732;
							final int fireDuration = 100 + Misc.random(98);
							final Object fireObj = new Object(fireId, x, y, c.heightLevel, 0, 10, -1, fireDuration + 10);
							c.getPacketSender().sendMessage("The fire catches and the logs begin to burn.");
							c.getPlayerAssistant().addSkillXP((int) l.getXp(), 11);
							c.getPlayerAssistant().walkTo(dir[0], dir[1]);
							if (c.tutorialProgress == 4) {
								c.getDialogueHandler().sendDialogues(3016, 943);
							}
							CycleEventHandler.getSingleton().addEvent(c, new CycleEvent() {
								@Override
								public void execute(CycleEventContainer container) {
									if (c.playerIsCooking) {
										Cooking.setCooking(c, false);
									}
									if (GameEngine.objectManager.objects.remove(fireObj)) {
										GameEngine.objectManager.updateObject(fireObj);
									}
									GameEngine.itemHandler.createGroundItem(c, 592, x, y, 1, c.getId());
									container.stop();
								}
								@Override
								public void stop() {
								}
							}, fireDuration);
							CycleEventHandler.getSingleton().addEvent(c, new CycleEvent() {

										@Override
										public void execute(CycleEventContainer container) {
											if (!c.isFiremaking) {
												c.turnPlayerTo(x, y);
											}
											container.stop();
										}

										@Override
										public void stop() {
										}
									}, 2);
							container.stop();
						} else {
							c.isFiremaking = false;
							stopFiremaking(c);
							container.stop();
							return;
						}
					}

					@Override
					public void stop() {
						stopFiremaking(c);
					}
				}, cycle);
				return;
			}
		}
	}
	
}
