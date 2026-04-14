package com.workdiary;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class WorkDiaryApplication {
    public static void main(String[] args) {
        SpringApplication.run(WorkDiaryApplication.class, args);
    }
}
