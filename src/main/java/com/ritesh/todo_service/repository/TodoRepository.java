package com.ritesh.todo_service.repository;

import com.base.utility.database.BaseRepository;
import com.ritesh.todo_service.entity.Todo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
@Repository
public interface TodoRepository extends BaseRepository<Todo, Long> {
    // Using BaseRepository's built-in soft delete support
    List<Todo> findByStatusAndDeletedFalse(Todo.Status status);

    Page<Todo> findByAssignedToAndDeletedFalse(String assignedTo, Pageable pageable);

    List<Todo> findByPriorityAndDeletedFalse(Todo.Priority priority);

    @Query("SELECT t FROM Todo t WHERE t.dueDate BETWEEN :start AND :end AND t.deleted = false")
    List<Todo> findTodosDueBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT t FROM Todo t WHERE t.dueDate < :now AND t.status != 'COMPLETED' AND t.deleted = false")
    List<Todo> findOverdueTodos(@Param("now") LocalDateTime now);

    List<Todo> findByCategoryAndDeletedFalse(String category);

    @Query("SELECT COUNT(t) FROM Todo t WHERE t.status = :status AND t.deleted = false")
    long countByStatus(@Param("status") Todo.Status status);
}
