package ru.jmdevelop.itrumtest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ItrumtestApplication {

    public static void main(String[] args) {
        SpringApplication.run(ItrumtestApplication.class, args);
    }

}
