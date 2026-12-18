package com.frutis.agroalerta_api.repository;

import com.frutis.agroalerta_api.model.Actuator;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActuatorRepository extends JpaRepository<Actuator, String> {
    List<Actuator> findByStationId(String stationId);
}