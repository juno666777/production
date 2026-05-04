package com.example.onlinecoursesystem;

import com.example.onlinecoursesystem.service.UserActionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableCaching
public class OnlineCourseSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(OnlineCourseSystemApplication.class, args);
	}

	@Bean
	public CommandLineRunner syncData(UserActionService userActionService) {
		return args -> {
			userActionService.syncViewCountsToRedis();
		};
	}

}
