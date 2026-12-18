package com.frutis.agroalerta_api.controller;

import com.frutis.agroalerta_api.model.Actuator;
import com.frutis.agroalerta_api.model.Sensor;
import com.frutis.agroalerta_api.repository.ActuatorRepository;
import com.frutis.agroalerta_api.repository.SensorRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/telemetry")
@CrossOrigin(origins = "*")
public class TelemetryController {

    private final SensorRepository sensorRepository;
    private final ActuatorRepository actuatorRepository;

    public TelemetryController(SensorRepository sensorRepository, ActuatorRepository actuatorRepository) {
        this.sensorRepository = sensorRepository;
        this.actuatorRepository = actuatorRepository;
    }

    @GetMapping("/sensors")
    public List<Sensor> getAllSensors() {
        return sensorRepository.findAll();
    }

    @GetMapping("/stations/{stationId}/sensors")
    public List<Sensor> getSensorsByStation(@PathVariable String stationId) {
        return sensorRepository.findByStationId(stationId);
    }

    @PutMapping("/stations/{stationId}/sensors/{typeName}")
    public ResponseEntity<Sensor> updateSensorStatus(
            @PathVariable String stationId,
            @PathVariable String typeName,
            @RequestBody Map<String, String> body) {
        return sensorRepository.findByStationIdAndTypeName(stationId, typeName)
                .map(sensor -> {
                    sensor.setStatusLabel(body.getOrDefault("statusLabel", sensor.getStatusLabel()));
                    sensor.setLastUpdate("Ahora");
                    return ResponseEntity.ok(sensorRepository.save(sensor));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/actuators")
    public List<Actuator> getAllActuators() {
        return actuatorRepository.findAll();
    }

    @GetMapping("/stations/{stationId}/actuators")
    public List<Actuator> getActuatorsByStation(@PathVariable String stationId) {
        return actuatorRepository.findByStationId(stationId);
    }

    @PutMapping("/actuators/{id}")
    public ResponseEntity<Actuator> toggleActuator(
            @PathVariable String id,
            @RequestBody Map<String, Boolean> body) {
        return actuatorRepository.findById(id)
                .map(actuator -> {
                    actuator.setOn(body.getOrDefault("isOn", !actuator.isOn()));
                    return ResponseEntity.ok(actuatorRepository.save(actuator));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
