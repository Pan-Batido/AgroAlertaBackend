package com.frutis.agroalerta_api.config;

import com.frutis.agroalerta_api.controller.AuthController;
import com.frutis.agroalerta_api.model.Actuator;
import com.frutis.agroalerta_api.model.Sensor;
import com.frutis.agroalerta_api.model.User;
import com.frutis.agroalerta_api.repository.ActuatorRepository;
import com.frutis.agroalerta_api.repository.SensorRepository;
import com.frutis.agroalerta_api.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(UserRepository userRepo, SensorRepository sensorRepo, ActuatorRepository actuatorRepo) {
        return args -> {
            if (userRepo.count() == 0) {
                createDemoUser(userRepo, "Supervisor General", "supervisor@frutis.cl", "super123", "SUPERVISOR");
                createDemoUser(userRepo, "Técnico Terreno", "tecnico@frutis.cl", "tecnico123", "TECNICO");
                createDemoUser(userRepo, "Gerente Agrícola", "gerente@frutis.cl", "gerente123", "GERENTE");
            }

            if (sensorRepo.count() == 0) {
                List<String> stations = List.of("c1", "c2", "c3", "ep");
                for (String st : stations) {
                    String prefix = st.toUpperCase();
                    sensorRepo.saveAll(List.of(
                            new Sensor(st + "_hs", st, "HUMEDAD_SUELO", st.equals("c1") ? 33.0 : 62.0, "OK", prefix + "-HS01", 88, "Hace 5 min"),
                            new Sensor(st + "_tp", st, "TEMPERATURA", st.equals("c3") ? 0.8 : 18.5, st.equals("c3") ? "Error" : "OK", prefix + "-TP01", 92, "Hace 2 min"),
                            new Sensor(st + "_hr", st, "HUMEDAD_RELATIVA", 74.0, "OK", prefix + "-HR01", 85, "Hace 5 min"),
                            new Sensor(st + "_rd", st, "RADIACION", 450.0, "OK", prefix + "-RD01", 95, "Hace 10 min"),
                            new Sensor(st + "_ne", st, "NIVEL_ESTANQUE", st.equals("ep") ? 22.0 : 68.0, "OK", prefix + "-NE01", 79, "Hace 3 min"),
                            new Sensor(st + "_cd", st, "CAUDAL", 16.4, "OK", prefix + "-CD01", 91, "Hace 1 min")
                    ));
                }
            }

            if (actuatorRepo.count() == 0) {
                List<String> stations = List.of("c1", "c2", "c3", "ep");
                for (String st : stations) {
                    String prefix = st.toUpperCase();
                    actuatorRepo.saveAll(List.of(
                            new Actuator(st + "_ev1", st, "Electroválvula Sector A", "ELECTROVALVULA", true, "Flujo nominal 12 L/s"),
                            new Actuator(st + "_ev2", st, "Electroválvula Sector B", "ELECTROVALVULA", false, "En espera"),
                            new Actuator(st + "_bm1", st, "Bomba de impulsión", "BOMBA", st.equals("ep"), "Presión 3.2 bar"),
                            new Actuator(st + "_ah1", st, "Sistema Anti-heladas", "ANTIHELADA", st.equals("c3"), "Aspersión térmica")
                    ));
                }
            }
        };
    }

    private void createDemoUser(UserRepository repo, String name, String email, String pass, String role) {
        String salt = AuthController.newSalt();
        String hash = AuthController.hashPassword(pass, salt);
        repo.save(new User(name, email, hash, salt, role));
    }
}