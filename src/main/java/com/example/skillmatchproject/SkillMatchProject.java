package com.example.skillmatchproject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class SkillMatchProject {

    public static void main(String[] args) {
        SpringApplication.run(SkillMatchProject.class, args);
    }
}
