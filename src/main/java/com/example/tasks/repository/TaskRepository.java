package com.example.tasks.repository;

import com.example.tasks.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import static com.example.tasks.util.Constants.Queries.EXISTS_TASK_BY_ID_AND_EXECUTOR_ID;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Page<Task> findAllByExecutor_Email(String email, Pageable pageable);

    @Query(EXISTS_TASK_BY_ID_AND_EXECUTOR_ID)
    boolean existsByIdAndExecutorId(@Param("taskId") Long taskId, @Param("userId") Long userId);
}