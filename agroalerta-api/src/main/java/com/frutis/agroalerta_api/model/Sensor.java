package com.frutis.agroalerta_api.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sensors")
public class Sensor {
    @Id
    private String id;

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(name = "type_name", nullable = false)
    private String typeName;

    private double value;

    @Column(name = "status_label", nullable = false)
    private String statusLabel;

    @Column(name = "sensor_code", nullable = false)
    private String sensorCode;

    private int battery;

    @Column(name = "last_update")
    private String lastUpdate;

    public Sensor() {}

    public Sensor(String id, String stationId, String typeName, double value, String statusLabel, String sensorCode, int battery, String lastUpdate) {
        this.id = id;
        this.stationId = stationId;
        this.typeName = typeName;
        this.value = value;
        this.statusLabel = statusLabel;
        this.sensorCode = sensorCode;
        this.battery = battery;
        this.lastUpdate = lastUpdate;
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }
    public String getStatusLabel() { return statusLabel; }
    public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }
    public String getSensorCode() { return sensorCode; }
    public void setSensorCode(String sensorCode) { this.sensorCode = sensorCode; }
    public int getBattery() { return battery; }
    public void setBattery(int battery) { this.battery = battery; }
    public String getLastUpdate() { return lastUpdate; }
    public void setLastUpdate(String lastUpdate) { this.lastUpdate = lastUpdate; }
}