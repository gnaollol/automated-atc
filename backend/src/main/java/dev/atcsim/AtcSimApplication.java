package dev.atcsim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AtcSimApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtcSimApplication.class, args);
    }
}
