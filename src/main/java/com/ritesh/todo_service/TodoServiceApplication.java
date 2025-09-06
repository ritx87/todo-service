package com.ritesh.todo_service;

import com.base.utility.database.BaseRepositoryImpl;
import com.base.utility.properties.LoggingProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;


@SpringBootApplication
@EnableAsync
@ComponentScan(basePackages = {
		"com.ritesh.todo_service",
		"com.base.utility"  // Include base-utility package
})
@EnableJpaRepositories(basePackages = {
		"com.ritesh.todo_service.repository",
},
		repositoryBaseClass = BaseRepositoryImpl.class)
@EnableConfigurationProperties({
		LoggingProperties.class
})
public class TodoServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TodoServiceApplication.class, args);
	}

}
