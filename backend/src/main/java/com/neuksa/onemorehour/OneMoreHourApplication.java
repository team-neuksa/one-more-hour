package com.neuksa.onemorehour;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OneMoreHourApplication {

	public static void main(String[] args) {
		SpringApplication.run(OneMoreHourApplication.class, args);
	}

}
