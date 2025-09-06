package com.ritesh.todo_service.service;

import com.base.utility.exception.type.BusinessException;
import com.base.utility.exception.utils.ErrorCode;
import com.base.utility.monitoring.CustomMetrics;
import com.base.utility.security.CurrentUserUtil;
import com.base.utility.utils.DateTimeUtils;
import com.base.utility.utils.ValidationUtils;
import com.ritesh.todo_service.dto.TodoRequest;
import com.ritesh.todo_service.dto.TodoResponse;
import com.ritesh.todo_service.entity.Todo;
import com.ritesh.todo_service.repository.TodoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TodoService {
    private final TodoRepository todoRepository;
    private final ExternalNotificationService notificationService;
    private final CustomMetrics customMetrics;
    private final CurrentUserUtil currentUserUtil;

    @Transactional
    public TodoResponse createTodo(TodoRequest request) {
        long startTime = System.currentTimeMillis();

        try {
            // Validation using ValidationUtils from base-utility
            ValidationUtils.requireNonBlank(request.title(), "title");

            // Business metrics from base-utility
            customMetrics.incrementBusinessEvent("todo.created", "creation");

            String currentUser = currentUserUtil.getCurrentUsername();
            log.info("Creating todo for user: {}", currentUser);

            Todo todo = Todo.builder()
                    .title(request.title())
                    .description(request.description())
                    .status(request.status() != null ? request.status() : Todo.Status.PENDING)
                    .priority(request.priority() != null ? request.priority() : Todo.Priority.MEDIUM)
                    .dueDate(request.dueDate())
                    .assignedTo(request.assignedTo() != null ? request.assignedTo() : currentUser)
                    .category(request.category())
                    .build();

            Todo savedTodo = todoRepository.save(todo);

            // Send notification asynchronously using WebClient from base-utility
            if (request.assignedTo() != null && !request.assignedTo().equals(currentUser)) {
                notificationService.sendTaskAssignmentNotification(savedTodo);
            }

            TodoResponse response = TodoResponse.from(savedTodo);

            // Record execution time
            long executionTime = System.currentTimeMillis() - startTime;
            customMetrics.recordBusinessEventDuration("todo.created", Duration.ofMillis(executionTime));

            return response;

        } catch (Exception e) {
            customMetrics.incrementErrorCount("todo_creation_error", e.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "Failed to create todo", e);
        }
    }

    @Transactional(readOnly = true)
    public TodoResponse getTodoById(Long id) {
        ValidationUtils.requireNonNull(id, "id");

        // Using BaseRepository's soft delete aware method
        Todo todo = todoRepository.findByIdActive(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Todo not found with id: " + id));

        customMetrics.incrementApiRequestCount("/todos/{id}", "GET", "200");
        return TodoResponse.from(todo);
    }

    @Transactional(readOnly = true)
    public Page<TodoResponse> getAllTodos(Pageable pageable) {
        // Using BaseRepository's pagination with soft delete support
        Page<Todo> todos = todoRepository.findAllActive(pageable);

        customMetrics.incrementApiRequestCount("/todos", "GET", "200");
        return todos.map(TodoResponse::from);
    }

    @Transactional(readOnly = true)
    public List<TodoResponse> getTodosByStatus(Todo.Status status) {
        ValidationUtils.requireNonNull(status, "status");

        List<Todo> todos = todoRepository.findByStatusAndDeletedFalse(status);
        customMetrics.incrementBusinessEvent("todo.filtered", "by_status");

        return todos.stream()
                .map(TodoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TodoResponse> getMyTodos() {
        String currentUser = currentUserUtil.getCurrentUsername();

        List<Todo> todos = todoRepository.findByAssignedToAndDeletedFalse(
                currentUser,
                Pageable.unpaged()
        ).getContent();

        customMetrics.incrementBusinessEvent("todo.filtered", "by_user");
        return todos.stream()
                .map(TodoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TodoResponse> getOverdueTodos() {
        List<Todo> overdueTodos = todoRepository.findOverdueTodos(LocalDateTime.now());

        customMetrics.setGaugeValue("todos.overdue.count", "Number of overdue todos",
                overdueTodos.size(), "status", "overdue");

        return overdueTodos.stream()
                .map(TodoResponse::from)
                .toList();
    }

    @Transactional
    public TodoResponse updateTodo(Long id, TodoRequest request) {
        ValidationUtils.requireNonNull(id, "id");
        ValidationUtils.requireNonBlank(request.title(), "title");

        Todo todo = todoRepository.findByIdActive(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Todo not found with id: " + id));

        // Update fields
        todo.setTitle(request.title());
        todo.setDescription(request.description());
        if (request.status() != null) {
            todo.setStatus(request.status());
        }
        if (request.priority() != null) {
            todo.setPriority(request.priority());
        }
        todo.setDueDate(request.dueDate());
        todo.setAssignedTo(request.assignedTo());
        todo.setCategory(request.category());

        Todo updatedTodo = todoRepository.save(todo);

        customMetrics.incrementBusinessEvent("todo.updated", "modification");
        return TodoResponse.from(updatedTodo);
    }

    @Transactional
    public TodoResponse markCompleted(Long id) {
        ValidationUtils.requireNonNull(id, "id");

        Todo todo = todoRepository.findByIdActive(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Todo not found with id: " + id));

        todo.markCompleted();
        Todo completedTodo = todoRepository.save(todo);

        // Send completion notification
        notificationService.sendTaskCompletionNotification(completedTodo);

        customMetrics.incrementBusinessEvent("todo.completed", "status_change");
        return TodoResponse.from(completedTodo);
    }

    @Transactional
    public void deleteTodo(Long id) {
        ValidationUtils.requireNonNull(id, "id");

        Todo todo = todoRepository.findByIdActive(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Todo not found with id: " + id));

        // Using BaseRepository's soft delete
        todoRepository.softDelete(todo);

        customMetrics.incrementBusinessEvent("todo.deleted", "removal");
        log.info("Todo {} soft deleted by user {}", id, currentUserUtil.getCurrentUsername());
    }

    @Transactional(readOnly = true)
    public List<TodoResponse> getTodosDueToday() {
        LocalDateTime startOfDay = DateTimeUtils.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1).minusSeconds(1);

        List<Todo> todosDueToday = todoRepository.findTodosDueBetween(startOfDay, endOfDay);

        customMetrics.setGaugeValue("todos.due_today.count", "Number of todos due today",
                todosDueToday.size(), "timeframe", "today");

        return todosDueToday.stream()
                .map(TodoResponse::from)
                .toList();
    }
}
