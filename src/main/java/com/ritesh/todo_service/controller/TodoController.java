package com.ritesh.todo_service.controller;

import com.base.utility.exception.response.BaseApiResponse;
import com.base.utility.monitoring.CustomMetrics;
import com.base.utility.security.RoleCheckUtil;
import com.ritesh.todo_service.dto.TodoRequest;
import com.ritesh.todo_service.dto.TodoResponse;
import com.ritesh.todo_service.entity.Todo;
import com.ritesh.todo_service.service.TodoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/todos")
@RequiredArgsConstructor
@Tag(name = "Todo Management", description = "APIs for managing todo items")
@SecurityRequirement(name = "Bearer Authentication")
public class TodoController {
    private final TodoService todoService;
    private final RoleCheckUtil roleCheckUtil;
    private final CustomMetrics customMetrics;

    @Operation(summary = "Create a new todo", description = "Creates a new todo item")
    @ApiResponse(responseCode = "201", description = "Todo created successfully")
    @PostMapping
    public ResponseEntity<BaseApiResponse<Map<String, TodoResponse>>> createTodo(@Valid @RequestBody TodoRequest todoRequest,HttpServletRequest request) {
        // Using RoleCheckUtil from base-utility for security
        roleCheckUtil.requireAuthentication();

        customMetrics.incrementApiRequestCount("/todos", "POST", "201");
        TodoResponse response = todoService.createTodo(todoRequest);
        BaseApiResponse<Map<String, TodoResponse>> baseApiResponse = BaseApiResponse.success(
                Map.of("todos", response),getRequestId(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(baseApiResponse);
    }

    @Operation(summary = "Get todo by ID", description = "Retrieves a specific todo by its ID")
    @GetMapping("/{id}")
    public ResponseEntity<BaseApiResponse<Map<String,TodoResponse>>> getTodoById(
            @Parameter(description = "Todo ID") @PathVariable Long id,
            HttpServletRequest request) {

        roleCheckUtil.requireAuthentication();
        TodoResponse response = todoService.getTodoById(id);
        BaseApiResponse<Map<String, TodoResponse>> baseApiResponse = BaseApiResponse.success(
                Map.of("todos", response),getRequestId(request)
        );
        return ResponseEntity.ok(baseApiResponse);
    }

    @Operation(summary = "Get all todos", description = "Retrieves all todos with pagination")
    @GetMapping
    public ResponseEntity<Page<TodoResponse>> getAllTodos(
            @PageableDefault(size = 20, sort = "createdDate") Pageable pageable) {

        roleCheckUtil.requireAuthentication();
        Page<TodoResponse> response = todoService.getAllTodos(pageable);

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get my todos", description = "Retrieves todos assigned to current user")
    @GetMapping("/my")
    public ResponseEntity<List<TodoResponse>> getMyTodos() {
        roleCheckUtil.requireAuthentication();

        List<TodoResponse> response = todoService.getMyTodos();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get todos by status", description = "Retrieves todos filtered by status")
    @GetMapping("/status/{status}")
    public ResponseEntity<List<TodoResponse>> getTodosByStatus(@PathVariable Todo.Status status) {
        roleCheckUtil.requireAuthentication();

        List<TodoResponse> response = todoService.getTodosByStatus(status);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get overdue todos", description = "Retrieves all overdue todos")
    @GetMapping("/overdue")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<List<TodoResponse>> getOverdueTodos() {
        // Using role-based security from base-utility
        roleCheckUtil.requireAnyRole("ADMIN", "MANAGER");

        List<TodoResponse> response = todoService.getOverdueTodos();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get todos due today", description = "Retrieves todos due today")
    @GetMapping("/due-today")
    public ResponseEntity<List<TodoResponse>> getTodosDueToday() {
        roleCheckUtil.requireAuthentication();

        List<TodoResponse> response = todoService.getTodosDueToday();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update todo", description = "Updates an existing todo")
    @PutMapping("/{id}")
    public ResponseEntity<TodoResponse> updateTodo(
            @PathVariable Long id,
            @Valid @RequestBody TodoRequest request) {

        roleCheckUtil.requireAuthentication();
        customMetrics.incrementApiRequestCount("/todos/{id}", "PUT", "200");

        TodoResponse response = todoService.updateTodo(id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Mark todo as completed", description = "Marks a todo as completed")
    @PatchMapping("/{id}/complete")
    public ResponseEntity<TodoResponse> markCompleted(@PathVariable Long id) {
        roleCheckUtil.requireAuthentication();

        TodoResponse response = todoService.markCompleted(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete todo", description = "Soft deletes a todo (admin only)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTodo(@PathVariable Long id) {
        // Using admin role check from base-utility
        roleCheckUtil.requireAdmin();

        todoService.deleteTodo(id);
        customMetrics.incrementApiRequestCount("/todos/{id}", "DELETE", "204");

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Health check", description = "Health check endpoint")
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Todo Service is healthy!");
    }

    private String getRequestId(HttpServletRequest request) {
        //return (String) request.getAttribute("correlationId");
        return MDC.get("correlationId");
    }
}
