package com.rs2.game.globalworldobjects;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.rs2.GameEngine;
import com.rs2.game.objects.Objects;
import com.rs2.game.players.Player;
import com.rs2.util.DoorData;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import com.rs2.world.clip.Region;

import static com.rs2.game.content.StaticObjectList.*;

/**
 * @author Killamess
 */
public class DoubleDoors {

    private static DoubleDoors singleton = null;

    private final List<DoubleDoors> doors = new ArrayList<>();

    private File doorFile;

    public static DoubleDoors getSingleton() {
        if (singleton == null) {
            singleton = new DoubleDoors(System.getProperty("user.dir") + "/data/doubledoors.json");
        }
        return singleton;
    }

    private DoubleDoors(String file) {
        doorFile = new File(file);
    }

    public DoubleDoors getDoor(int id, int x, int y, int z) {
        for (DoubleDoors d : doors) {
            if ((d.doorId == id || d.originalId == id) && d.z == z) {
                if ((d.x == x && d.y == y) || (d.originalX == x && d.originalY == y)) {
                    return d;
                }
            }
        }
        return null;
    }

    public boolean canReachDoor(Player player, int id, int x, int y, int z) {
        DoubleDoors d = getDoor(id, x, y, z);
        if (d == null) {
            return false;
        }
        return player.distanceToPoint(d.x, d.y) <= 1
                || player.distanceToPoint(d.originalX, d.originalY) <= 1;
    }

    public boolean handleDoor(Player player, int id, int x, int y, int z) {
        DoubleDoors doorClicked = getDoor(id, x, y, z);

        if (doorClicked == null) {
            //System.out.println("Door: " + id + " null debug at x: " + x + " y: " + y + ".");
            //GameEngine.objectHandler.placeObject(new Objects(-1, x, y, z, 0, 0, 0));
            return true;
        }
        if (!canReachDoor(player, id, x, y, z)) {
            return false;
        }
        if (doorClicked.doorId > 15000) {
            //	System.out.println("Door: " + id + " clicking debug x: " + x + " y: " + y + ".");
            return true; //nearly all of these are not opened
        }

        //Region.removeClipping(x, y, z);

        if (doorClicked.open == 0) {
            if (doorClicked.originalFace == 0) {
                DoubleDoors lowerDoor = getDoor(id - 3, x, y - 1, z);
                DoubleDoors upperDoor = getDoor(id + 3, x, y + 1, z);
                if (lowerDoor != null) {
                    changeLeftDoor(lowerDoor);
                    changeRightDoor(doorClicked);
                } else if (upperDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(upperDoor);
                }
            } else if (doorClicked.originalFace == 1) {
                DoubleDoors westDoor = getDoor(id - 3, x - 1, y, z);
                DoubleDoors eastDoor = getDoor(id + 3, x + 1, y, z);
                if (westDoor != null) {
                    changeLeftDoor(westDoor);
                    changeRightDoor(doorClicked);
                } else if (eastDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(eastDoor);
                }
            } else if (doorClicked.originalFace == 2) {
                int step = isAdjacentDoubleDoorId(id) ? ADJACENT_PAIR_STEP : DEFAULT_PAIR_STEP;
                DoubleDoors lowerDoor = getDoor(id - step, x, y + 1, z);
                DoubleDoors upperDoor = getDoor(id + step, x, y - 1, z);
                if (lowerDoor != null) {
                    changeLeftDoor(lowerDoor);
                    changeRightDoor(doorClicked);
                } else if (upperDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(upperDoor);
                }
            } else if (doorClicked.originalFace == 3) {
                DoubleDoors westDoor = getDoor(id + 3, x - 1, y, z);
                DoubleDoors eastDoor = getDoor(id - 3, x + 1, y, z);
                if (westDoor != null) {
                    changeLeftDoor(westDoor);
                    changeRightDoor(doorClicked);
                } else if (eastDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(eastDoor);
                }
            }
        } else if (doorClicked.open == 1) {
            if (doorClicked.originalFace == 0) {
                DoubleDoors westDoor  = getDoor(id - 3, x - 1, y, z);
                DoubleDoors upperDoor = getDoor(id + 3, x + 1, y, z);
                if (westDoor != null) {
                    changeLeftDoor(westDoor);
                    changeRightDoor(doorClicked);
                } else if (upperDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(upperDoor);
                }
            } else if (doorClicked.originalFace == 1) {
                DoubleDoors northDoor = getDoor(id - 3, x, y + 1, z);
                DoubleDoors southDoor = getDoor(id + 3, x, y - 1, z);
                if (northDoor != null) {
                    changeLeftDoor(northDoor);
                    changeRightDoor(doorClicked);
                } else if (southDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(southDoor);
                }
            } else if (doorClicked.originalFace == 2) {
                DoubleDoors westDoor = getDoor(id - 3, x - 1, y, z);
                DoubleDoors eastDoor = getDoor(id + 3, x, y - 1, z);
                if (westDoor != null) {
                    changeLeftDoor(westDoor);
                    changeRightDoor(doorClicked);
                } else if (eastDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(eastDoor);
                }
            } else if (doorClicked.originalFace == 3) {
                DoubleDoors northDoor = getDoor(id - 3, x, y + 1, z);
                DoubleDoors southDoor = getDoor(id + 3, x, y - 1, z);
                if (northDoor != null) {
                    changeLeftDoor(northDoor);
                    changeRightDoor(doorClicked);
                } else if (southDoor != null) {
                    changeLeftDoor(doorClicked);
                    changeRightDoor(southDoor);
                }
            }
        }
        return true;
    }

    public void changeLeftDoor(DoubleDoors d) {
        int xAdjustment = 0, yAdjustment = 0;

        if (d.open == 0) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                xAdjustment = -1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                yAdjustment = 1;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                xAdjustment = +1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                yAdjustment = -1;
            }
        } else if (d.open == 1) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                yAdjustment = -1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                xAdjustment = -1;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                xAdjustment = -1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                xAdjustment = -1;
            }
        }
        Region.removeObject(d.doorId, d.x, d.y, d.z, 0, d.currentFace);
        if (xAdjustment != 0 || yAdjustment != 0) {
            GameEngine.objectHandler.placeObject(new Objects(-1, d.x, d.y, d.z, 0, 0, 0));
        }
        if (d.x == d.originalX && d.y == d.originalY) {
            d.x += xAdjustment;
            d.y += yAdjustment;
        } else {
            GameEngine.objectHandler.placeObject(new Objects(-1, d.x, d.y, d.z, 0, 0, 0));
            d.x = d.originalX;
            d.y = d.originalY;
        }
        updateDoorId(d);
        int nextFace = getNextLeftFace(d);
        GameEngine.objectHandler.placeObject(new Objects(d.doorId, d.x, d.y, d.z, nextFace, 0, 0));
        Region.addObject(d.doorId, d.x, d.y, d.z, 0, nextFace, false);
    }

    private int getNextLeftFace(DoubleDoors d) {
        int f = d.originalFace;

        if (d.open == 0) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                f = 3;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                f = 0;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                f = 1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                f = 0;
            } else if (d.originalFace != d.currentFace) {
                f = d.originalFace;
            }
        } else if (d.open == 1) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                f = 1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                f = 2;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                f = 1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                f = 2;
            } else if (d.originalFace != d.currentFace) {
                f = d.originalFace;
            }
        }
        d.currentFace = f;
        return f;
    }

    public void changeRightDoor(DoubleDoors d) {
        int xAdjustment = 0, yAdjustment = 0;

        if (d.open == 0) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                xAdjustment = -1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                yAdjustment = 1;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                xAdjustment = +1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                yAdjustment = -1;
            }
        } else if (d.open == 1) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                xAdjustment = 1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                xAdjustment = -1;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                yAdjustment = -1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                xAdjustment = -1;
            }
        }
        Region.removeObject(d.doorId, d.x, d.y, d.z, 0, d.currentFace);
        if (xAdjustment != 0 || yAdjustment != 0) {
            GameEngine.objectHandler.placeObject(new Objects(-1, d.x, d.y, d.z, 0, 0, 0));
        }
        if (d.x == d.originalX && d.y == d.originalY) {
            d.x += xAdjustment;
            d.y += yAdjustment;
        } else {
            GameEngine.objectHandler.placeObject(new Objects(-1, d.x, d.y, d.z, 0, 0, 0));
            d.x = d.originalX;
            d.y = d.originalY;
        }
        updateDoorId(d);
        int nextFace = getNextRightFace(d);
        GameEngine.objectHandler.placeObject(new Objects(d.doorId, d.x, d.y, d.z, nextFace, 0, 0));
        Region.addObject(d.doorId, d.x, d.y, d.z, 0, nextFace, false);
    }

    private int getNextRightFace(DoubleDoors d) {
        int f = d.originalFace;

        if (d.open == 0) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                f = 1;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                f = 2;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                f = 3;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                f = 2;
            } else if (d.originalFace != d.currentFace) {
                f = d.originalFace;
            }
        } else if (d.open == 1) {
            if (d.originalFace == 0 && d.currentFace == 0) {
                f = 3;
            } else if (d.originalFace == 1 && d.currentFace == 1) {
                f = 0;
            } else if (d.originalFace == 2 && d.currentFace == 2) {
                f = 1;
            } else if (d.originalFace == 3 && d.currentFace == 3) {
                f = 2;
            } else if (d.originalFace != d.currentFace) {
                f = d.originalFace;
            }
        }
        d.currentFace = f;
        return f;
    }

    private int doorId;
    private int originalId;
    private int open;
    private int x;
    private int y;
    private int z;
    private int originalX;
    private int originalY;
    private int currentFace;
    private int originalFace;

    public DoubleDoors(int id, int x, int y, int z, int f, int open) {
        this.doorId = id;
        this.originalId = id;
        this.open = open;
        this.x = x;
        this.originalX = x;
        this.y = y;
        this.z = z;
        this.originalY = y;
        this.currentFace = f;
        this.originalFace = f;
    }

    public boolean isOpenDoor(int id) {
        for (int openDoor : OPEN_DOORS) {
            if (id == openDoor || id + 3 == openDoor) {
                return true;
            }
        }
        return false;
    }

    private static final int ADJACENT_PAIR_STEP = 1;
    private static final int DEFAULT_PAIR_STEP = 3;
    private static final int ADJACENT_OPEN_ID_STEP = 2;
    private static final int DEFAULT_OPEN_ID_STEP = 1;

    private static boolean isAdjacentDoubleDoorId(int id) {
        return id == DOOR_14751 || id == DOOR_14752 || id == DOOR_14753 || id == DOOR_14754;
    }

    private static void updateDoorId(DoubleDoors d) {
        int idStep = isAdjacentDoubleDoorId(d.originalId) ? ADJACENT_OPEN_ID_STEP : DEFAULT_OPEN_ID_STEP;
        if (d.doorId == d.originalId) {
            if (d.open == 0) {
                d.doorId += idStep;
            } else if (d.open == 1) {
                d.doorId -= idStep;
            }
        } else {
            d.doorId = d.originalId;
        }
    }

    //Have not found any others yet. Maybe only 1 type of double
    //doors exist to operate.
    private static final int[] OPEN_DOORS = {
            1520, 1517
    };

    public void load() {
        Gson gson = new Gson();
        long start = System.currentTimeMillis();
        try {
            Type collectionType = new TypeToken<DoorData[]>() {
            }.getType();
            DoorData[] doorData = gson.fromJson(new FileReader(doorFile), collectionType);

            for (DoorData data : doorData) {
                for (DoorData.Location location : data.getLocations()) {
                    doors.add(new DoubleDoors(data.getId(), location.getX(), location.getY(), location.getHeight(), data.getFace(), isOpenDoor(data.getId()) ? 1 : 0));
                }
            }

            //singleton.writeJsonDump();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        System.out.println("Loaded "+ doors.size() +" Double doors in "+ (System.currentTimeMillis() - start) +"ms.");
    }

    private void writeJsonDump() throws FileNotFoundException {
        try (Scanner scanner = new Scanner(new FileReader(doorFile))) {
            while (scanner.hasNextLine()) {
                processLine(scanner.nextLine());
            }
        }
    }

    protected void processLine(String line) {
		JSONArray array   = new JSONArray();
        Scanner scanner = new Scanner(line);
        scanner.useDelimiter(" ");
        try {
            while (scanner.hasNextLine()) {
                int id = Integer.parseInt(scanner.next());
                int x  = Integer.parseInt(scanner.next());
                int y  = Integer.parseInt(scanner.next());
                int f  = Integer.parseInt(scanner.next());
                int z  = Integer.parseInt(scanner.next());

				JSONObject object = new JSONObject();

				object.put("id", id);

				JSONArray  jsonArray = new JSONArray();
				JSONObject object1   = new JSONObject();
				object1.put("x", x);
				object1.put("y", y);
				object1.put("height", z);
				jsonArray.put(0, object1);
				object.put("locations", jsonArray);

				object.put("face", f);

				array.put(object);
            }
        } finally {
            scanner.close();

			try {
				FileWriter fileWriter = new FileWriter("doubledoors-dump.json");
				fileWriter.write(array.toString());

				System.out.println(array.toString());
			} catch (IOException e) {
				e.printStackTrace();
			}
        }
    }
}