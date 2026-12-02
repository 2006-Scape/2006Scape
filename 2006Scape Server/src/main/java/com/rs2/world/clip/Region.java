package com.rs2.world.clip;

import java.util.ArrayList;

import com.rs2.util.Misc;
import org.apollo.cache.def.ObjectDefinition;

import com.rs2.game.objects.Objects;

public class Region {
	
	private ArrayList<Objects> realObjects = new ArrayList<Objects>();
	private final int id;
	private final int[][][] clips = new int[4][][];
	private final int[][][] projectileClips = new int[4][][];
	private boolean members = false;

	public Region(int id, boolean members) {
		this.id = id;
		this.members = members;
	}

	public int id() {
		return id;
	}

	public boolean members() {
		return members;
	}

	public static boolean isMembers(int x, int y) {
		if (x >= 3272 && x <= 3320 && y >= 2752 && y <= 2809) {
			return false;
		}
		if (x >= 2640 && x <= 2677 && y >= 2638 && y <= 2679) {
			return false;
		}
		return getRegion(x, y).members();
	}
	
	/**
	 * Takes X Y coordinates, gives a region object
	 * 
	 * @param x coordinate X
	 * @param y coordinate Y
	 * @return Region object
	 */
	public static Region getRegion(int x, int y) {
	    int regionId = getRegionId(x,y);
	    for (Region region : RegionFactory.getRegions()) {
	        if (region.id() == regionId) {
	            return region;
	        }
	    }
	    return null;
	}
	
	/**
	 * Calculates regionId from X Y coordinates
	 * 
	 * @param x coordinate X
	 * @param y coordinate Y
	 * @return ID of target region
	 */
	public static int getRegionId(int x, int y) {
	    int regionX = x >> 3;
	    int regionY = y >> 3;
	    int regionId = (regionX / 8 << 8) + regionY / 8;
	    return regionId;
	}

	public static Objects getObject(int id, int x, int y, int z) {
		Region r = getRegion(x, y);
		if (r == null)
			return null;
		for (Objects o : r.realObjects) {
			if (o.objectId == id) {
				if (o.objectX == x && o.objectY == y && o.objectHeight == z) {
					return o;
				}
			}
		}
		return null;
	}

	public static boolean objectExists(int id, int x, int y, int z) {
	    Region r = getRegion(x, y);
	    if (r == null)
	        return false;
	    for (Objects o : r.realObjects) {
	        if (o.objectId == id) {
	            if (o.objectX == x && o.objectY == y && o.objectHeight == z) {
	                return true;
	            }
	        }
	    }
	    return false;
	}

	/**
	 * Returns true if a static scenery object (type >= 9, excluding ground decorations)
	 * occupies the given tile.
	 */
	public static boolean hasSceneryObject(int x, int y, int z) {
		Region r = getRegion(x, y);
		if (r == null) {
			return false;
		}
		for (Objects o : r.realObjects) {
			if (o.objectX == x && o.objectY == y && o.objectHeight == z
					&& o.objectType >= 9 && o.objectType != 22) {
				return true;
			}
		}
		return false;
	}

	private void addClip(int x, int y, int height, int shift) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (clips[height] == null) {
			clips[height] = new int[64][64];
		}
		clips[height][x - regionAbsX][y - regionAbsY] |= shift;
	}

	private void removeClip(int x, int y, int height) {
		final int regionAbsX = (id >> 8) * 64;
		final int regionAbsY = (id & 0xff) * 64;
		if (clips[height] == null) {
			clips[height] = new int[64][64];
		}
		clips[height][x - regionAbsX][y - regionAbsY] = 0;
	}

	public void removeClipping(int x, int y, int height) {
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x,y)) {
				r.removeClip(x, y, height);
				break;
			}
		}
	}

	public static void removeClipping(int x, int y, int height, int shift) {
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x, y)) {
				r.removeClip(x, y, height, shift);
				break;
			}
		}
	}

	private void removeClip(int x, int y, int height, int shift) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (clips[height] == null) {
			return;
		}
		clips[height][x - regionAbsX][y - regionAbsY] &= ~shift;
	}

	public static void removeProjectileClipping(int x, int y, int height, int shift) {
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x, y)) {
				r.removeProjectileClip(x, y, height, shift);
				break;
			}
		}
	}

	private void removeProjectileClip(int x, int y, int height, int shift) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (projectileClips[height] == null) {
			return;
		}
		projectileClips[height][x - regionAbsX][y - regionAbsY] &= ~shift;
	}

	private void addProjectileClip(int x, int y, int height, int shift) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (projectileClips[height] == null) {
			projectileClips[height] = new int[64][64];
		}
		projectileClips[height][x - regionAbsX][y - regionAbsY] |= shift;
	}

	public static boolean canMove(int x, int y, int z, int direction) {
		if (direction == 6) {
			if ((Region.getClipping(x, y - 1, z) & 0x1280102) == 0) {
				return true;
			}
		} else if (direction == 3) {
			if ((Region.getClipping(x - 1, y, z) & 0x1280108) == 0) {
				return true;
			}
		} else if (direction == 1) {
			if ((Region.getClipping(x, y + 1, z) & 0x1280120) == 0) {
				return true;
			}
		} else if (direction == 4) {
			if ((Region.getClipping(x + 1, y, z) & 0x1280180) == 0) {
				return true;
			}
		} else if (direction == 5) {
			if ((Region.getClipping(x - 1, y - 1, z) & 0x128010e) == 0
					&& (Region.getClipping(x - 1, y, z) & 0x1280108) == 0
					&& (Region.getClipping(x, y - 1, z) & 0x1280102) == 0) {
				return true;
			}
		} else if (direction == 0) {
			if ((Region.getClipping(x - 1, y + 1, z) & 0x1280138) == 0
					&& (Region.getClipping(x - 1, y, z) & 0x1280108) == 0
					&& (Region.getClipping(x, y + 1, z) & 0x1280120) == 0) {
				return true;
			}
		} else if (direction == 7) {
			if ((Region.getClipping(x + 1, y - 1, z) & 0x1280183) == 0
					&& (Region.getClipping(x + 1, y, z) & 0x1280180) == 0
					&& (Region.getClipping(x, y - 1, z) & 0x1280102) == 0) {
				return true;
			}
		} else if (direction == 2) {
			if ((Region.getClipping(x + 1, y + 1, z) & 0x12801e0) == 0
					&& (Region.getClipping(x + 1, y, z) & 0x1280180) == 0
					&& (Region.getClipping(x, y + 1, z) & 0x1280120) == 0) {
				return true;
			}
		} else if (direction == -1) {
			throw new IllegalArgumentException("Invalid direction: " + direction);
		}

		return false;
	}

	public static boolean canShoot(int x, int y, int z, int direction) {
		if (direction == 0) {
			return !projectileBlockedNorthWest(x, y, z) && !projectileBlockedNorth(x, y, z)
					&& !projectileBlockedWest(x, y, z);
		} else if (direction == 1) {
			return !projectileBlockedNorth(x, y, z);
		} else if (direction == 2) {
			return !projectileBlockedNorthEast(x, y, z) && !projectileBlockedNorth(x, y, z)
					&& !projectileBlockedEast(x, y, z);
		} else if (direction == 3) {
			return !projectileBlockedWest(x, y, z);
		} else if (direction == 4) {
			return !projectileBlockedEast(x, y, z);
		} else if (direction == 5) {
			return !projectileBlockedSouthWest(x, y, z) && !projectileBlockedSouth(x, y, z)
					&& !projectileBlockedWest(x, y, z);
		} else if (direction == 6) {
			return !projectileBlockedSouth(x, y, z);
		} else if (direction == 7) {
			return !projectileBlockedSouthEast(x, y, z) && !projectileBlockedSouth(x, y, z)
					&& !projectileBlockedEast(x, y, z);
		}
		return false;
	}

	public static boolean projectileBlockedNorth(int x, int y, int z) {
		return (getProjectileClipping(x, y + 1, z) & 0x1280120) != 0;
	}

	public static boolean projectileBlockedEast(int x, int y, int z) {
		return (getProjectileClipping(x + 1, y, z) & 0x1280180) != 0;
	}

	public static boolean projectileBlockedSouth(int x, int y, int z) {
		return (getProjectileClipping(x, y - 1, z) & 0x1280102) != 0;
	}

	public static boolean projectileBlockedWest(int x, int y, int z) {
		return (getProjectileClipping(x - 1, y, z) & 0x1280108) != 0;
	}

	public static boolean projectileBlockedNorthEast(int x, int y, int z) {
		return (getProjectileClipping(x + 1, y + 1, z) & 0x12801e0) != 0;
	}

	public static boolean projectileBlockedNorthWest(int x, int y, int z) {
		return (getProjectileClipping(x - 1, y + 1, z) & 0x1280138) != 0;
	}

	public static boolean projectileBlockedSouthEast(int x, int y, int z) {
		return (getProjectileClipping(x + 1, y - 1, z) & 0x1280183) != 0;
	}

	public static boolean projectileBlockedSouthWest(int x, int y, int z) {
		return (getProjectileClipping(x - 1, y - 1, z) & 0x128010e) != 0;
	}

	public static boolean canMove(int startX, int startY, int endX, int endY, int height, int xLength, int yLength) {
		int diffX = endX - startX;
		int diffY = endY - startY;
		int max = Math.max(Math.abs(diffX), Math.abs(diffY));
		for (int ii = 0; ii < max; ii++) {
			int currentX = endX - diffX;
			int currentY = endY - diffY;
			for (int i = 0; i < xLength; i++) {
				for (int i2 = 0; i2 < yLength; i2++)
					if (diffX < 0 && diffY < 0) {
						if ((getClipping((currentX + i) - 1,
								(currentY + i2) - 1, height) & 0x128010e) != 0
								|| (getClipping((currentX + i) - 1, currentY
										+ i2, height) & 0x1280108) != 0
								|| (getClipping(currentX + i,
										(currentY + i2) - 1, height) & 0x1280102) != 0)
							return false;
					} else if (diffX > 0 && diffY > 0) {
						if ((getClipping(currentX + i + 1, currentY + i2 + 1,
								height) & 0x12801e0) != 0
								|| (getClipping(currentX + i + 1,
										currentY + i2, height) & 0x1280180) != 0
								|| (getClipping(currentX + i,
										currentY + i2 + 1, height) & 0x1280120) != 0)
							return false;
					} else if (diffX < 0 && diffY > 0) {
						if ((getClipping((currentX + i) - 1, currentY + i2 + 1,
								height) & 0x1280138) != 0
								|| (getClipping((currentX + i) - 1, currentY
										+ i2, height) & 0x1280108) != 0
								|| (getClipping(currentX + i,
										currentY + i2 + 1, height) & 0x1280120) != 0)
							return false;
					} else if (diffX > 0 && diffY < 0) {
						if ((getClipping(currentX + i + 1, (currentY + i2) - 1,
								height) & 0x1280183) != 0
								|| (getClipping(currentX + i + 1,
										currentY + i2, height) & 0x1280180) != 0
								|| (getClipping(currentX + i,
										(currentY + i2) - 1, height) & 0x1280102) != 0)
							return false;
					} else if (diffX > 0 && diffY == 0) {
						if ((getClipping(currentX + i + 1, currentY + i2,
								height) & 0x1280180) != 0)
							return false;
					} else if (diffX < 0 && diffY == 0) {
						if ((getClipping((currentX + i) - 1, currentY + i2,
								height) & 0x1280108) != 0)
							return false;
					} else if (diffX == 0 && diffY > 0) {
						if ((getClipping(currentX + i, currentY + i2 + 1,
								height) & 0x1280120) != 0)
							return false;
					} else if (diffX == 0
							&& diffY < 0
							&& (getClipping(currentX + i, (currentY + i2) - 1,
									height) & 0x1280102) != 0)
						return false;

			}

			if (diffX < 0)
				diffX++;
			else if (diffX > 0)
				diffX--;
			if (diffY < 0)
				diffY++;
			else if (diffY > 0)
				diffY--;
		}

		return true;
	}

	private int getClip(int x, int y, int height) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (clips[height] == null) {
			return 0;
		}
		return clips[height][x - regionAbsX][y - regionAbsY];
	}

	private int getProjectileClip(int x, int y, int height) {
		int regionAbsX = (id >> 8) * 64;
		int regionAbsY = (id & 0xff) * 64;
		if (projectileClips[height] == null) {
			return 0;
		}
		return projectileClips[height][x - regionAbsX][y - regionAbsY];
	}

	/**
	 * Adds clipping to whichever region matches provided XYZ.
	 * 
	 * @param x coordinate X
	 * @param y coordinate Y
	 * @param height coordinate Z
	 * @param shift uuuuh shift?
	 */
	public static void addClipping(int x, int y, int height, int shift) {
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x, y)) {
				r.addClip(x, y, height, shift);
				break;
			}
		}
	}

	private static void addProjectileClipping(int x, int y, int height, int shift) {
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x,y)) {
				r.addProjectileClip(x, y, height, shift);
				break;
			}
		}
	}

	private static void addClippingForVariableObject(int x, int y, int height,
			int type, int direction, boolean flag) {
		if (type == 0) {
			if (direction == 0) {
				addClipping(x, y, height, 128);
				addClipping(x - 1, y, height, 8);
			} else if (direction == 1) {
				addClipping(x, y, height, 2);
				addClipping(x, y + 1, height, 32);
			} else if (direction == 2) {
				addClipping(x, y, height, 8);
				addClipping(x + 1, y, height, 128);
			} else if (direction == 3) {
				addClipping(x, y, height, 32);
				addClipping(x, y - 1, height, 2);
			}
		} else if (type == 1 || type == 3) {
			if (direction == 0) {
				addClipping(x, y, height, 1);
				addClipping(x - 1, y, height, 16);
			} else if (direction == 1) {
				addClipping(x, y, height, 4);
				addClipping(x + 1, y + 1, height, 64);
			} else if (direction == 2) {
				addClipping(x, y, height, 16);
				addClipping(x + 1, y - 1, height, 1);
			} else if (direction == 3) {
				addClipping(x, y, height, 64);
				addClipping(x - 1, y - 1, height, 4);
			}
		} else if (type == 2) {
			if (direction == 0) {
				addClipping(x, y, height, 130);
				addClipping(x - 1, y, height, 8);
				addClipping(x, y + 1, height, 32);
			} else if (direction == 1) {
				addClipping(x, y, height, 10);
				addClipping(x, y + 1, height, 32);
				addClipping(x + 1, y, height, 128);
			} else if (direction == 2) {
				addClipping(x, y, height, 40);
				addClipping(x + 1, y, height, 128);
				addClipping(x, y - 1, height, 2);
			} else if (direction == 3) {
				addClipping(x, y, height, 160);
				addClipping(x, y - 1, height, 2);
				addClipping(x - 1, y, height, 8);
			}
		}
		if (flag) {
			if (type == 0) {
				if (direction == 0) {
					addClipping(x, y, height, 65536);
					addClipping(x - 1, y, height, 4096);
				} else if (direction == 1) {
					addClipping(x, y, height, 1024);
					addClipping(x, y + 1, height, 16384);
				} else if (direction == 2) {
					addClipping(x, y, height, 4096);
					addClipping(x + 1, y, height, 65536);
				} else if (direction == 3) {
					addClipping(x, y, height, 16384);
					addClipping(x, y - 1, height, 1024);
				}
			}
			if (type == 1 || type == 3) {
				if (direction == 0) {
					addClipping(x, y, height, 512);
					addClipping(x - 1, y + 1, height, 8192);
				} else if (direction == 1) {
					addClipping(x, y, height, 2048);
					addClipping(x + 1, y + 1, height, 32768);
				} else if (direction == 2) {
					addClipping(x, y, height, 8192);
					addClipping(x + 1, y + 1, height, 512);
				} else if (direction == 3) {
					addClipping(x, y, height, 32768);
					addClipping(x - 1, y - 1, height, 2048);
				}
			} else if (type == 2) {
				if (direction == 0) {
					addClipping(x, y, height, 66560);
					addClipping(x - 1, y, height, 4096);
					addClipping(x, y + 1, height, 16384);
				} else if (direction == 1) {
					addClipping(x, y, height, 5120);
					addClipping(x, y + 1, height, 16384);
					addClipping(x + 1, y, height, 65536);
				} else if (direction == 2) {
					addClipping(x, y, height, 20480);
					addClipping(x + 1, y, height, 65536);
					addClipping(x, y - 1, height, 1024);
				} else if (direction == 3) {
					addClipping(x, y, height, 81920);
					addClipping(x, y - 1, height, 1024);
					addClipping(x - 1, y, height, 4096);
				}
			}
		}
	}

	private static void addProjectileClippingForVariableObject(int x, int y, int height,
													 int type, int direction, boolean flag) {
		if (type == 0) {
			if (direction == 0) {
				addProjectileClipping(x, y, height, 128);
				addProjectileClipping(x - 1, y, height, 8);
			} else if (direction == 1) {
				addProjectileClipping(x, y, height, 2);
				addProjectileClipping(x, y + 1, height, 32);
			} else if (direction == 2) {
				addProjectileClipping(x, y, height, 8);
				addProjectileClipping(x + 1, y, height, 128);
			} else if (direction == 3) {
				addProjectileClipping(x, y, height, 32);
				addProjectileClipping(x, y - 1, height, 2);
			}
		} else if (type == 1 || type == 3) {
			if (direction == 0) {
				addProjectileClipping(x, y, height, 1);
				addProjectileClipping(x - 1, y, height, 16);
			} else if (direction == 1) {
				addProjectileClipping(x, y, height, 4);
				addProjectileClipping(x + 1, y + 1, height, 64);
			} else if (direction == 2) {
				addProjectileClipping(x, y, height, 16);
				addProjectileClipping(x + 1, y - 1, height, 1);
			} else if (direction == 3) {
				addProjectileClipping(x, y, height, 64);
				addProjectileClipping(x - 1, y - 1, height, 4);
			}
		} else if (type == 2) {
			if (direction == 0) {
				addProjectileClipping(x, y, height, 130);
				addProjectileClipping(x - 1, y, height, 8);
				addProjectileClipping(x, y + 1, height, 32);
			} else if (direction == 1) {
				addProjectileClipping(x, y, height, 10);
				addProjectileClipping(x, y + 1, height, 32);
				addProjectileClipping(x + 1, y, height, 128);
			} else if (direction == 2) {
				addProjectileClipping(x, y, height, 40);
				addProjectileClipping(x + 1, y, height, 128);
				addProjectileClipping(x, y - 1, height, 2);
			} else if (direction == 3) {
				addProjectileClipping(x, y, height, 160);
				addProjectileClipping(x, y - 1, height, 2);
				addProjectileClipping(x - 1, y, height, 8);
			}
		}
		if (flag) {
			if (type == 0) {
				if (direction == 0) {
					addProjectileClipping(x, y, height, 65536);
					addProjectileClipping(x - 1, y, height, 4096);
				} else if (direction == 1) {
					addProjectileClipping(x, y, height, 1024);
					addProjectileClipping(x, y + 1, height, 16384);
				} else if (direction == 2) {
					addProjectileClipping(x, y, height, 4096);
					addProjectileClipping(x + 1, y, height, 65536);
				} else if (direction == 3) {
					addProjectileClipping(x, y, height, 16384);
					addProjectileClipping(x, y - 1, height, 1024);
				}
			}
			if (type == 1 || type == 3) {
				if (direction == 0) {
					addProjectileClipping(x, y, height, 512);
					addProjectileClipping(x - 1, y + 1, height, 8192);
				} else if (direction == 1) {
					addProjectileClipping(x, y, height, 2048);
					addProjectileClipping(x + 1, y + 1, height, 32768);
				} else if (direction == 2) {
					addProjectileClipping(x, y, height, 8192);
					addProjectileClipping(x + 1, y + 1, height, 512);
				} else if (direction == 3) {
					addProjectileClipping(x, y, height, 32768);
					addProjectileClipping(x - 1, y - 1, height, 2048);
				}
			} else if (type == 2) {
				if (direction == 0) {
					addProjectileClipping(x, y, height, 66560);
					addProjectileClipping(x - 1, y, height, 4096);
					addProjectileClipping(x, y + 1, height, 16384);
				} else if (direction == 1) {
					addProjectileClipping(x, y, height, 5120);
					addProjectileClipping(x, y + 1, height, 16384);
					addProjectileClipping(x + 1, y, height, 65536);
				} else if (direction == 2) {
					addProjectileClipping(x, y, height, 20480);
					addProjectileClipping(x + 1, y, height, 65536);
					addProjectileClipping(x, y - 1, height, 1024);
				} else if (direction == 3) {
					addProjectileClipping(x, y, height, 81920);
					addProjectileClipping(x, y - 1, height, 1024);
					addProjectileClipping(x - 1, y, height, 4096);
				}
			}
		}
	}

	private static void addClippingForSolidObject(int x, int y, int height,
			int xLength, int yLength, boolean flag) {
		int clipping = 256;
		if (flag) {
			clipping += 0x20000;
		}
		for (int i = x; i < x + xLength; i++) {
			for (int i2 = y; i2 < y + yLength; i2++) {
				addClipping(i, i2, height, clipping);
			}
		}
	}

	private static void addProjectileClippingForSolidObject(int x, int y, int height,
												  int xLength, int yLength, boolean flag) {
		int clipping = 256;
		if (flag) {
			clipping += 0x20000;
		}
		for (int i = x; i < x + xLength; i++) {
			for (int i2 = y; i2 < y + yLength; i2++) {
				addProjectileClipping(i, i2, height, clipping);
			}
		}
	}

	/**
	 * 
	 * Adds object to region
	 * 
	 * @param objectId
	 * @param x
	 * @param y
	 * @param height
	 * @param type
	 * @param direction
	 * @param startUp
	 */
	public static void addObject(int objectId, int x, int y, int height, int type, int direction, boolean startUp) {
		ObjectDefinition def = ObjectDefinition.lookup(objectId);
		if (def == null) {
			return;
		}
		int xLength;
		int yLength;
		if (direction != 1 && direction != 3) {
			xLength = def.getWidth();
			yLength = def.getLength();
		} else {
			xLength = def.getLength();
			yLength = def.getWidth();
		}
		if (type == 22) {
			if (def.isInteractive() && def.isSolid()) {
				addClipping(x, y, height, 0x200000);
				if (def.isImpenetrable()) {
					addProjectileClipping(x, y, height, 0x200000);
				}
			}
		} else if (type >= 9) {
			if (def.isSolid()) {
				addClippingForSolidObject(x, y, height, xLength, yLength, def.isClipped());
				if (def.isImpenetrable()) {
					addProjectileClippingForSolidObject(x, y, height, xLength, yLength, def.isClipped());
				}
			}
		} else if (type >= 0 && type <= 3) {
			if (def.isSolid()) {
				addClippingForVariableObject(x, y, height, type, direction, def.isClipped());
				if (def.isImpenetrable()) {
					addProjectileClippingForVariableObject(x, y, height, type, direction, def.isClipped());
				}
			}
		}
		Region r = getRegion(x, y);
		if (r != null) {
		    if (startUp)
		        r.realObjects.add(new Objects(objectId, x, y, height, direction, type, 0));
		    else if (!objectExists(objectId, x, y, height))
		        r.realObjects.add(new Objects(objectId, x, y, height, direction, type, 0));
		}
	}

	private static void removeClippingForSolidObject(int x, int y, int height,
			int xLength, int yLength, boolean flag) {
		int clipping = 256;
		if (flag) {
			clipping += 0x20000;
		}
		for (int i = x; i < x + xLength; i++) {
			for (int i2 = y; i2 < y + yLength; i2++) {
				removeClipping(i, i2, height, clipping);
			}
		}
	}

	private static void removeProjectileClippingForSolidObject(int x, int y, int height,
			int xLength, int yLength, boolean flag) {
		int clipping = 256;
		if (flag) {
			clipping += 0x20000;
		}
		for (int i = x; i < x + xLength; i++) {
			for (int i2 = y; i2 < y + yLength; i2++) {
				removeProjectileClipping(i, i2, height, clipping);
			}
		}
	}

	private static void removeClippingForVariableObject(int x, int y, int height,
			int type, int direction, boolean flag) {
		if (type == 0) {
			if (direction == 0) {
				removeClipping(x, y, height, 128);
				removeClipping(x - 1, y, height, 8);
			} else if (direction == 1) {
				removeClipping(x, y, height, 2);
				removeClipping(x, y + 1, height, 32);
			} else if (direction == 2) {
				removeClipping(x, y, height, 8);
				removeClipping(x + 1, y, height, 128);
			} else if (direction == 3) {
				removeClipping(x, y, height, 32);
				removeClipping(x, y - 1, height, 2);
			}
		} else if (type == 1 || type == 3) {
			if (direction == 0) {
				removeClipping(x, y, height, 1);
				removeClipping(x - 1, y, height, 16);
			} else if (direction == 1) {
				removeClipping(x, y, height, 4);
				removeClipping(x + 1, y + 1, height, 64);
			} else if (direction == 2) {
				removeClipping(x, y, height, 16);
				removeClipping(x + 1, y - 1, height, 1);
			} else if (direction == 3) {
				removeClipping(x, y, height, 64);
				removeClipping(x - 1, y - 1, height, 4);
			}
		} else if (type == 2) {
			if (direction == 0) {
				removeClipping(x, y, height, 130);
				removeClipping(x - 1, y, height, 8);
				removeClipping(x, y + 1, height, 32);
			} else if (direction == 1) {
				removeClipping(x, y, height, 10);
				removeClipping(x, y + 1, height, 32);
				removeClipping(x + 1, y, height, 128);
			} else if (direction == 2) {
				removeClipping(x, y, height, 40);
				removeClipping(x + 1, y, height, 128);
				removeClipping(x, y - 1, height, 2);
			} else if (direction == 3) {
				removeClipping(x, y, height, 160);
				removeClipping(x, y - 1, height, 2);
				removeClipping(x - 1, y, height, 8);
			}
		}
		if (flag) {
			if (type == 0) {
				if (direction == 0) {
					removeClipping(x, y, height, 65536);
					removeClipping(x - 1, y, height, 4096);
				} else if (direction == 1) {
					removeClipping(x, y, height, 1024);
					removeClipping(x, y + 1, height, 16384);
				} else if (direction == 2) {
					removeClipping(x, y, height, 4096);
					removeClipping(x + 1, y, height, 65536);
				} else if (direction == 3) {
					removeClipping(x, y, height, 16384);
					removeClipping(x, y - 1, height, 1024);
				}
			}
			if (type == 1 || type == 3) {
				if (direction == 0) {
					removeClipping(x, y, height, 512);
					removeClipping(x - 1, y + 1, height, 8192);
				} else if (direction == 1) {
					removeClipping(x, y, height, 2048);
					removeClipping(x + 1, y + 1, height, 32768);
				} else if (direction == 2) {
					removeClipping(x, y, height, 8192);
					removeClipping(x + 1, y + 1, height, 512);
				} else if (direction == 3) {
					removeClipping(x, y, height, 32768);
					removeClipping(x - 1, y - 1, height, 2048);
				}
			} else if (type == 2) {
				if (direction == 0) {
					removeClipping(x, y, height, 66560);
					removeClipping(x - 1, y, height, 4096);
					removeClipping(x, y + 1, height, 16384);
				} else if (direction == 1) {
					removeClipping(x, y, height, 5120);
					removeClipping(x, y + 1, height, 16384);
					removeClipping(x + 1, y, height, 65536);
				} else if (direction == 2) {
					removeClipping(x, y, height, 20480);
					removeClipping(x + 1, y, height, 65536);
					removeClipping(x, y - 1, height, 1024);
				} else if (direction == 3) {
					removeClipping(x, y, height, 81920);
					removeClipping(x, y - 1, height, 1024);
					removeClipping(x - 1, y, height, 4096);
				}
			}
		}
	}

	private static void removeProjectileClippingForVariableObject(int x, int y, int height,
			int type, int direction, boolean flag) {
		if (type == 0) {
			if (direction == 0) {
				removeProjectileClipping(x, y, height, 128);
				removeProjectileClipping(x - 1, y, height, 8);
			} else if (direction == 1) {
				removeProjectileClipping(x, y, height, 2);
				removeProjectileClipping(x, y + 1, height, 32);
			} else if (direction == 2) {
				removeProjectileClipping(x, y, height, 8);
				removeProjectileClipping(x + 1, y, height, 128);
			} else if (direction == 3) {
				removeProjectileClipping(x, y, height, 32);
				removeProjectileClipping(x, y - 1, height, 2);
			}
		} else if (type == 1 || type == 3) {
			if (direction == 0) {
				removeProjectileClipping(x, y, height, 1);
				removeProjectileClipping(x - 1, y, height, 16);
			} else if (direction == 1) {
				removeProjectileClipping(x, y, height, 4);
				removeProjectileClipping(x + 1, y + 1, height, 64);
			} else if (direction == 2) {
				removeProjectileClipping(x, y, height, 16);
				removeProjectileClipping(x + 1, y - 1, height, 1);
			} else if (direction == 3) {
				removeProjectileClipping(x, y, height, 64);
				removeProjectileClipping(x - 1, y - 1, height, 4);
			}
		} else if (type == 2) {
			if (direction == 0) {
				removeProjectileClipping(x, y, height, 130);
				removeProjectileClipping(x - 1, y, height, 8);
				removeProjectileClipping(x, y + 1, height, 32);
			} else if (direction == 1) {
				removeProjectileClipping(x, y, height, 10);
				removeProjectileClipping(x, y + 1, height, 32);
				removeProjectileClipping(x + 1, y, height, 128);
			} else if (direction == 2) {
				removeProjectileClipping(x, y, height, 40);
				removeProjectileClipping(x + 1, y, height, 128);
				removeProjectileClipping(x, y - 1, height, 2);
			} else if (direction == 3) {
				removeProjectileClipping(x, y, height, 160);
				removeProjectileClipping(x, y - 1, height, 2);
				removeProjectileClipping(x - 1, y, height, 8);
			}
		}
		if (flag) {
			if (type == 0) {
				if (direction == 0) {
					removeProjectileClipping(x, y, height, 65536);
					removeProjectileClipping(x - 1, y, height, 4096);
				} else if (direction == 1) {
					removeProjectileClipping(x, y, height, 1024);
					removeProjectileClipping(x, y + 1, height, 16384);
				} else if (direction == 2) {
					removeProjectileClipping(x, y, height, 4096);
					removeProjectileClipping(x + 1, y, height, 65536);
				} else if (direction == 3) {
					removeProjectileClipping(x, y, height, 16384);
					removeProjectileClipping(x, y - 1, height, 1024);
				}
			}
			if (type == 1 || type == 3) {
				if (direction == 0) {
					removeProjectileClipping(x, y, height, 512);
					removeProjectileClipping(x - 1, y + 1, height, 8192);
				} else if (direction == 1) {
					removeProjectileClipping(x, y, height, 2048);
					removeProjectileClipping(x + 1, y + 1, height, 32768);
				} else if (direction == 2) {
					removeProjectileClipping(x, y, height, 8192);
					removeProjectileClipping(x + 1, y + 1, height, 512);
				} else if (direction == 3) {
					removeProjectileClipping(x, y, height, 32768);
					removeProjectileClipping(x - 1, y - 1, height, 2048);
				}
			} else if (type == 2) {
				if (direction == 0) {
					removeProjectileClipping(x, y, height, 66560);
					removeProjectileClipping(x - 1, y, height, 4096);
					removeProjectileClipping(x, y + 1, height, 16384);
				} else if (direction == 1) {
					removeProjectileClipping(x, y, height, 5120);
					removeProjectileClipping(x, y + 1, height, 16384);
					removeProjectileClipping(x + 1, y, height, 65536);
				} else if (direction == 2) {
					removeProjectileClipping(x, y, height, 20480);
					removeProjectileClipping(x + 1, y, height, 65536);
					removeProjectileClipping(x, y - 1, height, 1024);
				} else if (direction == 3) {
					removeProjectileClipping(x, y, height, 81920);
					removeProjectileClipping(x, y - 1, height, 1024);
					removeProjectileClipping(x - 1, y, height, 4096);
				}
			}
		}
	}

	public static void removeObject(int objectId, int x, int y, int height, int type, int direction) {
		ObjectDefinition def = ObjectDefinition.lookup(objectId);
		if (def == null) {
			return;
		}
		int xLength;
		int yLength;
		if (direction != 1 && direction != 3) {
			xLength = def.getWidth();
			yLength = def.getLength();
		} else {
			xLength = def.getLength();
			yLength = def.getWidth();
		}
		if (type == 22) {
			if (def.isInteractive() && def.isSolid()) {
				removeClipping(x, y, height, 0x200000);
				if (def.isImpenetrable()) {
					removeProjectileClipping(x, y, height, 0x200000);
				}
			}
		} else if (type >= 9) {
			if (def.isSolid()) {
				removeClippingForSolidObject(x, y, height, xLength, yLength, def.isClipped());
				if (def.isImpenetrable()) {
					removeProjectileClippingForSolidObject(x, y, height, xLength, yLength, def.isClipped());
				}
			}
		} else if (type >= 0 && type <= 3) {
			if (def.isSolid()) {
				removeClippingForVariableObject(x, y, height, type, direction, def.isClipped());
				if (def.isImpenetrable()) {
					removeProjectileClippingForVariableObject(x, y, height, type, direction, def.isClipped());
				}
			}
		}
		Region r = getRegion(x, y);
		if (r != null) {
			r.realObjects.removeIf(o -> o.objectId == objectId && o.objectX == x && o.objectY == y && o.objectHeight == height);
		}
	}

	public static void removeObject(Objects o) {
		if (o != null) {
			removeObject(o.objectId, o.objectX, o.objectY, o.objectHeight, o.objectType, o.objectFace);
		}
	}

	public static void removeObject(int id, int x, int y, int height) {
		Objects o = getObject(id, x, y, height);
		if (o != null) {
			removeObject(o);
		}
	}

	public static int getClipping(int x, int y, int height) {
		if (height > 3) {
			height = 0; //this doesn't seem good
		}
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x,y)) {
				return r.getClip(x, y, height);
			}
		}
		return 0;
	}

	public static int getProjectileClipping(int x, int y, int height) {
		if (height > 3) {
			height = 0;
		}
		for (Region r : RegionFactory.getRegions()) {
			if (r.id() == getRegionId(x,y)) {
				return r.getProjectileClip(x, y, height);
			}
		}
		return 0;
	}

	public static boolean getClipping(int x, int y, int height, int moveTypeX,
			int moveTypeY) {
		try {
			if (height > 3) {
				height = 0;
			}
			if (moveTypeX == 0 && moveTypeY == 0) {
				return true;
			}
			int dir = Misc.directionFromDelta(moveTypeX, moveTypeY);
			return canMove(x, y, height, dir);
		} catch (Exception e) {
			return false;
		}
	}

	public static boolean canReach(int playerX, int playerY, int height,
								   int objX, int objY, int sizeX, int sizeY,
								   int type, int face, int walkToMask) {
		if (type == 22) {
			return playerX >= objX && playerX <= objX + sizeX - 1
					&& playerY >= objY && playerY <= objY + sizeY - 1;
		}
		if ((type >= 0 && type <= 3) || type == 9) {
			return canReachWall(playerX, playerY, height, objX, objY, type, face);
		}
		if (type >= 6 && type <= 8) {
			return canReachWallDecoration(playerX, playerY, height, objX, objY, type, face);
		}
		if (type == 10 || type == 11) {
			int rotatedMask = (face != 0) ? ((walkToMask << face & 0xf) | (walkToMask >> (4 - face))) : walkToMask;
			return canReachObject(playerX, playerY, height, objX, objY, sizeX, sizeY, rotatedMask);
		}
		return canReachObject(playerX, playerY, height, objX, objY, sizeX, sizeY, walkToMask);
	}

	public static boolean canReachWall(int playerX, int playerY, int height,
									   int objX, int objY, int type, int face) {
		if (playerX == objX && playerY == objY) {
			return true;
		}
		if (type == 0) {
			if (face == 0) {
				if (playerX == objX - 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280180) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x1280120) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 0x1280102) == 0) {
					return true;
				}
			} else if (face == 1) {
				if (playerX == objX && playerY == objY + 1) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 0x1280102) == 0) {
					return true;
				}
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280108) == 0) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280180) == 0) {
					return true;
				}
			} else if (face == 2) {
				if (playerX == objX + 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280108) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x1280120) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 0x1280102) == 0) {
					return true;
				}
			} else if (face == 3) {
				if (playerX == objX && playerY == objY - 1) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x1280120) == 0) {
					return true;
				}
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280108) == 0) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280180) == 0) {
					return true;
				}
			}
		}
		if (type == 2) {
			if (face == 0) {
				if (playerX == objX - 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280180) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 0x1280102) == 0) {
					return true;
				}
			} else if (face == 1) {
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280108) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 0x1280102) == 0) {
					return true;
				}
			} else if (face == 2) {
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280108) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x1280120) == 0) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1) {
					return true;
				}
			} else if (face == 3) {
				if (playerX == objX - 1 && playerY == objY) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x1280120) == 0) {
					return true;
				}
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x1280180) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1) {
					return true;
				}
			}
		}
		if (type == 9) {
			if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x20) == 0) {
				return true;
			}
			if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 2) == 0) {
				return true;
			}
			if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 8) == 0) {
				return true;
			}
			if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x80) == 0) {
				return true;
			}
		}
		return false;
	}

	public static boolean canReachWallDecoration(int playerX, int playerY, int height,
												 int objX, int objY, int type, int face) {
		if (playerX == objX && playerY == objY) {
			return true;
		}
		if (type == 6 || type == 7) {
			if (type == 7) {
				face = (face + 2) & 3;
			}
			if (face == 0) {
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x80) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 2) == 0) {
					return true;
				}
			} else if (face == 1) {
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 8) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 2) == 0) {
					return true;
				}
			} else if (face == 2) {
				if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 8) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x20) == 0) {
					return true;
				}
			} else if (face == 3) {
				if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x80) == 0) {
					return true;
				}
				if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x20) == 0) {
					return true;
				}
			}
		}
		if (type == 8) {
			if (playerX == objX && playerY == objY + 1 && (getClipping(playerX, playerY, height) & 0x20) == 0) {
				return true;
			}
			if (playerX == objX && playerY == objY - 1 && (getClipping(playerX, playerY, height) & 2) == 0) {
				return true;
			}
			if (playerX == objX - 1 && playerY == objY && (getClipping(playerX, playerY, height) & 8) == 0) {
				return true;
			}
			if (playerX == objX + 1 && playerY == objY && (getClipping(playerX, playerY, height) & 0x80) == 0) {
				return true;
			}
		}
		return false;
	}

	public static boolean canReachObject(int playerX, int playerY, int height,
										 int objX, int objY, int sizeX, int sizeY, int walkToMask) {
		int objMaxX = objX + sizeX - 1;
		int objMaxY = objY + sizeY - 1;

		if (playerX >= objX && playerX <= objMaxX && playerY >= objY && playerY <= objMaxY) {
			return true;
		}

		if (playerX == objX - 1 && playerY >= objY && playerY <= objMaxY
				&& (getClipping(playerX, playerY, height) & 8) == 0 && (walkToMask & 8) == 0) {
			return true;
		}
		if (playerX == objMaxX + 1 && playerY >= objY && playerY <= objMaxY
				&& (getClipping(playerX, playerY, height) & 0x80) == 0 && (walkToMask & 2) == 0) {
			return true;
		}
		if (playerY == objY - 1 && playerX >= objX && playerX <= objMaxX
				&& (getClipping(playerX, playerY, height) & 2) == 0 && (walkToMask & 4) == 0) {
			return true;
		}
		if (playerY == objMaxY + 1 && playerX >= objX && playerX <= objMaxX
				&& (getClipping(playerX, playerY, height) & 0x20) == 0 && (walkToMask & 1) == 0) {
			return true;
		}
		return false;
	}

	public static boolean canReachNpcMelee(int playerX, int playerY, int height,
										   int npcX, int npcY, int npcSize) {
		int npcMaxX = npcX + npcSize - 1;
		int npcMaxY = npcY + npcSize - 1;

		if (playerX >= npcX && playerX <= npcMaxX && playerY >= npcY && playerY <= npcMaxY) {
			return false;
		}

		if (playerX == npcX - 1 && playerY >= npcY && playerY <= npcMaxY
				&& (getClipping(playerX, playerY, height) & 8) == 0
				&& (getClipping(npcX, playerY, height) & 0x80) == 0) {
			return true;
		}
		if (playerX == npcMaxX + 1 && playerY >= npcY && playerY <= npcMaxY
				&& (getClipping(playerX, playerY, height) & 0x80) == 0
				&& (getClipping(npcMaxX, playerY, height) & 8) == 0) {
			return true;
		}
		if (playerY == npcY - 1 && playerX >= npcX && playerX <= npcMaxX
				&& (getClipping(playerX, playerY, height) & 2) == 0
				&& (getClipping(playerX, npcY, height) & 0x20) == 0) {
			return true;
		}
		if (playerY == npcMaxY + 1 && playerX >= npcX && playerX <= npcMaxX
				&& (getClipping(playerX, playerY, height) & 0x20) == 0
				&& (getClipping(playerX, npcMaxY, height) & 2) == 0) {
			return true;
		}

		return false;
	}

	public static boolean canReachNpc(int playerX, int playerY, int height,
									  int npcX, int npcY, int npcSize) {
		if (canReachNpcMelee(playerX, playerY, height, npcX, npcY, npcSize)) {
			return true;
		}

		int npcMaxX = npcX + npcSize - 1;
		int npcMaxY = npcY + npcSize - 1;

		if (playerX == npcX - 2 && playerY >= npcY && playerY <= npcMaxY) {
			if ((getClipping(playerX, playerY, height) & 8) == 0
					&& PathFinder.isProjectilePathClear(playerX, playerY, height, npcX, playerY)) {
				return true;
			}
		}
		if (playerX == npcMaxX + 2 && playerY >= npcY && playerY <= npcMaxY) {
			if ((getClipping(playerX, playerY, height) & 0x80) == 0
					&& PathFinder.isProjectilePathClear(playerX, playerY, height, npcMaxX, playerY)) {
				return true;
			}
		}
		if (playerY == npcY - 2 && playerX >= npcX && playerX <= npcMaxX) {
			if ((getClipping(playerX, playerY, height) & 2) == 0
					&& PathFinder.isProjectilePathClear(playerX, playerY, height, playerX, npcY)) {
				return true;
			}
		}
		if (playerY == npcMaxY + 2 && playerX >= npcX && playerX <= npcMaxX) {
			if ((getClipping(playerX, playerY, height) & 0x20) == 0
					&& PathFinder.isProjectilePathClear(playerX, playerY, height, playerX, npcMaxY)) {
				return true;
			}
		}

		return false;
	}

	public static boolean canReachHalberd(int playerX, int playerY, int height,
										  int npcX, int npcY, int npcSize) {
		if (canReachNpcMelee(playerX, playerY, height, npcX, npcY, npcSize)) {
			return true;
		}
		int npcMaxX = npcX + npcSize - 1;
		int npcMaxY = npcY + npcSize - 1;
		if (playerX >= npcX && playerX <= npcMaxX && playerY >= npcY && playerY <= npcMaxY) {
			return false;
		}
		int closestX = Math.max(npcX, Math.min(playerX, npcMaxX));
		int closestY = Math.max(npcY, Math.min(playerY, npcMaxY));
		int dx = Math.abs(playerX - closestX);
		int dy = Math.abs(playerY - closestY);
		if (Math.max(dx, dy) <= 2) {
			return PathFinder.isProjectilePathClear(playerX, playerY, height, closestX, closestY);
		}
		return false;
	}

}
