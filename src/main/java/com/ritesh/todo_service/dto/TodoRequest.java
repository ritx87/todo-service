package com.ritesh.todo_service.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ritesh.todo_service.entity.Todo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.With;

import java.time.LocalDateTime;

@Builder
@With
public record TodoRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title cannot exceed 200 characters")
        String title,

        @Size(max = 1000, message = "Description cannot exceed 1000 characters")
        String description,

        Todo.Status status,
        Todo.Priority priority,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime dueDate,

        String assignedTo,
        String category
) {
}
