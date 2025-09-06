package com.ritesh.todo_service.service;

import com.base.utility.monitoring.CustomMetrics;
import com.base.utility.webclient.WebClientHelper;
import com.ritesh.todo_service.dto.NotificationRequest;
import com.ritesh.todo_service.entity.Todo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalNotificationService {
    private final WebClientHelper webClientHelper;
    private final CustomMetrics customMetrics;

    @Async
    public CompletableFuture<Void> sendTaskAssignmentNotification(Todo todo) {
        return CompletableFuture.runAsync(() -> {
            long startTime = System.currentTimeMillis();

            try {
                NotificationRequest request = NotificationRequest.builder()
                        .to(todo.getAssignedTo())
                        .subject("New Task Assigned: " + todo.getTitle())
                        .message("You have been assigned a new task: " + todo.getTitle())
                        .type("TASK_ASSIGNMENT")
                        .build();

                // Using WebClient from base-utility (mock external service)
                String response = webClientHelper.post(
                        "https://jsonplaceholder.typicode.com/posts",
                        request,
                        String.class
                );

                log.info("Task assignment notification sent successfully: {}", response);

                long executionTime = System.currentTimeMillis() - startTime;
                customMetrics.recordExternalServiceDuration("notification-service", "send_assignment",
                        Duration.ofMillis(executionTime));
                customMetrics.incrementExternalServiceCall("notification-service", "send_assignment", "success");

            } catch (Exception e) {
                log.error("Failed to send task assignment notification", e);
                customMetrics.incrementExternalServiceCall("notification-service", "send_assignment", "error");
                customMetrics.incrementErrorCount("notification_error", e.getClass().getSimpleName());
            }
        });
    }

    @Async
    public CompletableFuture<Void> sendTaskCompletionNotification(Todo todo) {
        return CompletableFuture.runAsync(() -> {
            long startTime = System.currentTimeMillis();

            try {
                NotificationRequest request = NotificationRequest.builder()
                        .to(todo.getCreatedBy())
                        .subject("Task Completed: " + todo.getTitle())
                        .message("Task '" + todo.getTitle() + "' has been completed by " + todo.getAssignedTo())
                        .type("TASK_COMPLETION")
                        .build();

                // Using WebClient from base-utility
                String response = webClientHelper.post(
                        "https://jsonplaceholder.typicode.com/posts",
                        request,
                        String.class
                );

                log.info("Task completion notification sent successfully: {}", response);

                long executionTime = System.currentTimeMillis() - startTime;
                customMetrics.recordExternalServiceDuration("notification-service", "send_completion",
                        Duration.ofMillis(executionTime));
                customMetrics.incrementExternalServiceCall("notification-service", "send_completion", "success");

            } catch (Exception e) {
                log.error("Failed to send task completion notification", e);
                customMetrics.incrementExternalServiceCall("notification-service", "send_completion", "error");
                customMetrics.incrementErrorCount("notification_error", e.getClass().getSimpleName());
            }
        });
    }
}
