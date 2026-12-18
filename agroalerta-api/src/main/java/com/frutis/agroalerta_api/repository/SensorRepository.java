package com.frutis.agroalerta_api.repository;

import com.frutis.agroalerta_api.model.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SensorRepository extends JpaRepository<Sensor, String> {
    List<Sensor> findByStationId(String stationId);
    Optional<Sensor> findByStationIdAndTypeName(String stationId, String typeName);
}