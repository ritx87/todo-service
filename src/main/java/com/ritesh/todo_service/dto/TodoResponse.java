package com.ritesh.todo_service.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ritesh.todo_service.entity.Todo;
import lombok.Builder;
import lombok.With;

import java.time.LocalDateTime;

@Builder
@With
public record TodoResponse(
        Long id,
        String title,
        String description,
        Todo.Status status,
        Todo.Priority priority,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime dueDate,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime completedDate,

        String assignedTo,
        String category,
        boolean overdue,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime createdDate,

        String createdBy,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime lastModifiedDate,

        String lastModifiedBy
) {
    public static TodoResponse from(Todo todo) {
        return TodoResponse.builder()
                .id(todo.getId())
                .title(todo.getTitle())
                .description(todo.getDescription())
                .status(todo.getStatus())
                .priority(todo.getPriority())
                .dueDate(todo.getDueDate())
                .completedDate(todo.getCompletedDate())
                .assignedTo(todo.getAssignedTo())
                .category(todo.getCategory())
                .overdue(todo.isOverdue())
                .createdDate(todo.getCreatedDate())
                .createdBy(todo.getCreatedBy())
                .lastModifiedDate(todo.getLastModifiedDate())
                .lastModifiedBy(todo.getLastModifiedBy())
                .build();
    }
}
