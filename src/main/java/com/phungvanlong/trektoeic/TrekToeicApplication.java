package com.phungvanlong.trektoeic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class TrekToeicApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrekToeicApplication.class, args);
    }

}
