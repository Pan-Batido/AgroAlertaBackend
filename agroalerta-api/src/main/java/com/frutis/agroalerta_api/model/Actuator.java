package com.frutis.agroalerta_api.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "actuators")
public class Actuator {
    @Id
    private String id;

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(nullable = false)
    private String name;

    @Column(name = "type_name", nullable = false)
    private String typeName;

    @JsonProperty("isOn")
    @Column(name = "is_on")
    private boolean isOn;

    private String detail;

    public Actuator() {}

    public Actuator(String id, String stationId, String name, String typeName, boolean isOn, String detail) {
        this.id = id;
        this.stationId = stationId;
        this.name = name;
        this.typeName = typeName;
        this.isOn = isOn;
        this.detail = detail;
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }
    public boolean isOn() { return isOn; }
    public void setOn(boolean on) { isOn = on; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
