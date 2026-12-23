package io.github.rustijan.personalcalendar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PersonalCalendarApplication {

    public static void main(String[] args) {
        SpringApplication.run(PersonalCalendarApplication.class, args);
    }
}
