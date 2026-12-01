package com.rs2.game.npcs;

import com.rs2.event.CycleEvent;
import com.rs2.event.CycleEventContainer;
import com.rs2.event.CycleEventHandler;
import com.rs2.game.players.Player;
import com.rs2.world.clip.PathFinder;
import com.rs2.world.clip.Region;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Routes player interactions to NPCs and invokes them once they are in reach.
 */
public final class NpcInteraction {

	private NpcInteraction() {
	}

	public static void handle(Player player, int clickType, Consumer<Npc> onReached) {
		if (player.npcClickIndex < 0 || player.npcClickIndex >= NpcHandler.npcs.length
				|| NpcHandler.npcs[player.npcClickIndex] == null) {
			return;
		}
		Npc npc = NpcHandler.npcs[player.npcClickIndex];
		player.npcType = npc.npcType;
		boolean startedOnNpcTile = clickType == 1
				&& NpcData.inNpc(npc.getX(), npc.getY(), npc.getSize(), player.getX(), player.getY());

		if (canReach(player, npc, clickType)) {
			player.stopMovement();
			player.turnPlayerTo(npc.getX(), npc.getY());
			npc.facePlayer(player);
			onReached.accept(npc);
		} else {
			// The clicked NPC supersedes movement from earlier packets in this batch.
			// Clear both the pending client command and its already-built route before
			// asking the pathfinder to approach this interaction's reach distance.
			player.newWalkCmdSteps = 0;
			player.resetWalkingQueue();
			if (clickType == 1) {
				boolean routed = findRouteToNpcAdjacentTile(player, npc);
				if (!routed && startedOnNpcTile) {
					findRouteOffNpcTile(player, npc);
				}
			} else {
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
						boolean steppedOffOverlappingNpc = startedOnNpcTile
								&& !NpcData.inNpc(targetNpc.getX(), targetNpc.getY(), targetNpc.getSize(), player.getX(), player.getY())
								&& isGeometricallyAdjacent(player, targetNpc);
						if (canReach(player, targetNpc, clickType) || steppedOffOverlappingNpc) {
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

	/**
	 * Talk-to interactions require an adjacent tile. Other NPC actions retain
	 * their existing line-of-sight reach behavior.
	 */
	private static boolean canReach(Player player, Npc npc, int clickType) {
		if (clickType == 1) {
			return Region.canReachNpcMelee(player.getX(), player.getY(), player.heightLevel,
					npc.getX(), npc.getY(), npc.getSize());
		}
		return Region.canReachNpc(player.getX(), player.getY(), player.heightLevel,
				npc.getX(), npc.getY(), npc.getSize());
	}

	private static boolean findRouteToNpcAdjacentTile(Player player, Npc npc) {
		return findRouteToNpcTile(player, npc, true);
	}

	private static boolean findRouteOffNpcTile(Player player, Npc npc) {
		return findRouteToNpcTile(player, npc, false);
	}

	private static boolean findRouteToNpcTile(Player player, Npc npc, boolean requireNpcReach) {
		int npcX = npc.getX();
		int npcY = npc.getY();
		int size = npc.getSize();
		List<int[]> candidates = new ArrayList<>();
		for (int offset = -1; offset <= size; offset++) {
			candidates.add(new int[]{npcX + offset, npcY - 1});
			candidates.add(new int[]{npcX + offset, npcY + size});
			if (offset >= 0 && offset < size) {
				candidates.add(new int[]{npcX - 1, npcY + offset});
				candidates.add(new int[]{npcX + size, npcY + offset});
			}
		}
		candidates.sort(Comparator.comparingInt(tile ->
				Math.abs(player.getX() - tile[0]) + Math.abs(player.getY() - tile[1])));

		for (int[] tile : candidates) {
			if ((!requireNpcReach || Region.canReachNpcMelee(tile[0], tile[1], player.heightLevel, npcX, npcY, size))
					&& PathFinder.getPathFinder().findRoute(player, tile[0], tile[1], false, 1, 1)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isGeometricallyAdjacent(Player player, Npc npc) {
		int deltaX = player.getX() < npc.getX() ? npc.getX() - player.getX()
				: Math.max(0, player.getX() - (npc.getX() + npc.getSize() - 1));
		int deltaY = player.getY() < npc.getY() ? npc.getY() - player.getY()
				: Math.max(0, player.getY() - (npc.getY() + npc.getSize() - 1));
		return deltaX + deltaY == 1;
	}
}
