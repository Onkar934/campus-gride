package com.campusgrid.model;

import java.util.ArrayList;
import java.util.List;

public class Role {
    private long id;
    private String name;
    private String label;
    private String color;
    private List<String> permissions = new ArrayList<String>();

    public boolean has(String permission) {
        return permissions.contains(permission);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public List<String> getPermissions() { return permissions; }
    public void setPermissions(List<String> permissions) { this.permissions = permissions; }
}
