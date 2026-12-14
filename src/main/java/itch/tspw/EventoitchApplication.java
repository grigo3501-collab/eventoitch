package itch.tspw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// Clase principal: Run As > Spring Boot App
@SpringBootApplication
@EnableScheduling   // activa las tareas programadas (recordatorios de eventos)
public class EventoitchApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchApplication.class, args);
	}

}
