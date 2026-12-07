package com.campusgrid.model;

import com.campusgrid.util.Json;
import java.util.Map;

/** A room with the floor and building it is on. */
public class Room implements Json.JsonSource {
    private long id;
    private String code;
    private String name;
    private String type;
    private int capacity;
    private long floorId;
    private String floorName;
    private String buildingName;
    private int posX;
    private int posY;
    private int width;
    private int height;

    public boolean isTeaching() { return RoomTypes.isTeaching(type); }
    public String getPlace() { return buildingName + ", " + floorName; }

    public Map<String, Object> toJson() {
        return Json.map("id", id, "code", code, "name", name, "type", type, "typeLabel", RoomTypes.label(type), "teaching", isTeaching(),
                "capacity", capacity, "x", posX, "y", posY, "w", width, "h", height, "floorId", floorId, "place", getPlace());
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public long getFloorId() { return floorId; }
    public void setFloorId(long floorId) { this.floorId = floorId; }
    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public int getPosX() { return posX; }
    public void setPosX(int posX) { this.posX = posX; }
    public int getPosY() { return posY; }
    public void setPosY(int posY) { this.posY = posY; }
    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }
    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }
}
