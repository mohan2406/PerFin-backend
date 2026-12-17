package com.perfin.perfin_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class PerfinApiApplication {
	public static void main(String[] args) {
		SpringApplication.run(PerfinApiApplication.class, args);
	}
}
