package com.modaexpress.microservicio_resenas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.modaexpress")
@EntityScan(basePackages = "com.modaexpress.resenas.model")
@EnableJpaRepositories(basePackages = "com.modaexpress.resenas.repository")
public class MicroservicioResenasApplication {

	public static void main(String[] args) {
		SpringApplication.run(MicroservicioResenasApplication.class, args);
	}

}
