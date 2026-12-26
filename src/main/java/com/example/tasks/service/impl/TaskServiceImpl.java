package com.example.tasks.service.impl;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.entity.Task;
import com.example.tasks.entity.User;
import com.example.tasks.events.TaskEvent;
import com.example.tasks.events.TaskEventPublisher;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.TaskNotFoundException;
import com.example.tasks.mapper.TaskMapper;
import com.example.tasks.repository.TaskRepository;
import com.example.tasks.service.TaskService;
import com.example.tasks.service.UserService;
import com.example.tasks.service.ValidationService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Cache.*;
import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Errors.TASK_NOT_FOUND;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Rabbit.*;
import static com.example.tasks.util.Constants.Security.ADMIN_PRE_AUTHORIZE;
import static com.example.tasks.util.Constants.Security.USER_PRE_AUTHORIZE;
import static com.example.tasks.util.Constants.Task.*;
import static com.example.tasks.util.Constants.Validation.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskEventPublisher eventPublisher;
    private final TaskMapper taskMapper;
    private final UserService userService;
    private final ValidationService validationService;

    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Transactional
    @CacheEvict(value = TASKS, allEntries = true)
    @Override
    public TaskResponseDto create(TaskCreationDto dto) {
        User admin = userService.getCurrentUser();
        User executor = userService.getByLogin(dto.executor());

        Task task = taskMapper.toEntity(dto);

        task.setAdmin(admin);
        task.setExecutor(executor);

        Task savedTask = taskRepository.save(task);

        publishTaskEvent(savedTask, CREATED_EVENT, savedTask.getTitle());

        log.info(TASK_CREATED, savedTask.getId());

        return taskMapper.toDto(savedTask);
    }

    @PreAuthorize(USER_PRE_AUTHORIZE)
    @Transactional(readOnly = true)
    @Cacheable(value = TASKS, key = ALL_TASKS_KEY)
    @Override
    public List<TaskResponseDto> getAll(Integer page, Integer size, List<String> sort) {
        log.info(GET_ALL_TASKS, page, size, sort);

        Pageable pageable = createPageable(page, size, sort);

        Page<Task> tasks = userService.isAdmin() ? taskRepository.findAll(pageable)
                : findTasksByCurrentExecutor(pageable);

        return toResponseList(tasks);
    }

    @PreAuthorize(USER_PRE_AUTHORIZE)
    @Transactional(readOnly = true)
    @Cacheable(value = TASKS, key = SEARCH_TASKS_KEY)
    @Override
    public List<TaskResponseDto> search(TaskSearchDto criteria, Integer page, Integer size, List<String> sort) {
        log.info(SEARCH_TASKS, criteria, page, size, sort);

        Pageable pageable = createPageable(page, size, sort);

        Specification<Task> specification = buildSpecification(criteria);

        if (!userService.isAdmin()) {
            Long userId = userService.getCurrentUser().getId();

            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get(EXECUTOR_FIELD).get(EXECUTOR_ID_PATH), userId));
        }

        Page<Task> tasks = taskRepository.findAll(specification, pageable);

        return toResponseList(tasks);
    }

    @PreAuthorize(USER_PRE_AUTHORIZE)
    @Transactional(readOnly = true)
    @Cacheable(value = TASKS, key = TASK_BY_ID_KEY)
    @Override
    public TaskResponseDto getById(Long id) {
        log.info(GET_TASK_BY_ID, id);

        checkExecutorAccess(id);

        Task task = getTaskEntity(id);

        return taskMapper.toDto(task);
    }

    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Transactional
    @CacheEvict(value = TASKS, allEntries = true)
    @Override
    public TaskResponseDto update(TaskEditDto dto) {
        Task task = getTaskEntity(dto.id());

        User executor = userService.getByLogin(dto.executor());

        taskMapper.updateEntity(dto, task);

        task.setExecutor(executor);
        task.setLastModifiedAt(Instant.now());

        Task updatedTask = taskRepository.save(task);

        publishTaskEvent(updatedTask, UPDATED_EVENT, updatedTask.getTitle());

        log.info(TASK_UPDATED, updatedTask.getId());

        return taskMapper.toDto(updatedTask);
    }

    @PreAuthorize(USER_PRE_AUTHORIZE)
    @Transactional
    @CacheEvict(value = TASKS, allEntries = true)
    @Override
    public TaskResponseDto updateStatus(TaskStatusUpdateDto dto) {
        checkExecutorAccess(dto.id());

        Task task = getTaskEntity(dto.id());

        taskMapper.updateStatus(dto, task);

        task.setLastModifiedAt(Instant.now());

        Task updatedTask = taskRepository.save(task);

        publishTaskEvent(updatedTask, STATUS_UPDATED_EVENT, updatedTask.getStatus().name());

        log.info(TASK_STATUS_UPDATED, updatedTask.getId(), updatedTask.getStatus());

        return taskMapper.toDto(updatedTask);
    }

    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Transactional
    @CacheEvict(value = TASKS, allEntries = true)
    @Override
    public boolean delete(Long id) {
        Task task = getTaskEntity(id);

        publishTaskEvent(task, DELETED_EVENT, task.getTitle());

        taskRepository.delete(task);

        log.info(TASK_DELETED, id);

        return true;
    }

    @Override
    public void checkExecutorAccess(Long taskId) {
        if (userService.isAdmin()) {
            return;
        }

        Long currentUserId = userService.getCurrentUser().getId();

        boolean assigned = taskRepository.existsByIdAndExecutorId(taskId, currentUserId);

        if (!assigned) {
            throw new TaskAccessDeniedException(ACCESS_DENIED);
        }
    }

    @Override
    public void checkTaskExists(Long id) {
        getTaskEntity(id);
    }

    private void publishTaskEvent(Task task, String eventType, String details) {
        eventPublisher.publish(new TaskEvent(task.getId(), eventType, details));
    }

    private Page<Task> findTasksByCurrentExecutor(Pageable pageable) {
        String email = userService.getCurrentUser().getEmail();

        return taskRepository.findAllByExecutor_Email(email, pageable);
    }

    private List<TaskResponseDto> toResponseList(Page<Task> tasks) {
        return tasks.map(taskMapper::toDto).getContent();
    }

    private Task getTaskEntity(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, id)));
    }

    private Pageable createPageable(Integer page, Integer size, List<String> sort) {
        Sort sorting = createSort(sort);

        if (Objects.isNull(page) && Objects.isNull(size)) {
            return Pageable.unpaged(sorting);
        }

        validationService.validatePagination(page, size);

        int pageNumber = Objects.isNull(page) ? DEFAULT_PAGE : page;
        int pageSize = Objects.isNull(size) ? DEFAULT_PAGE_SIZE : size;

        return PageRequest.of(pageNumber, pageSize, sorting);
    }

    private Sort createSort(List<String> sort) {
        if (Objects.isNull(sort) || sort.isEmpty()) {
            return Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD);
        }

        List<Sort.Order> orders = sort.stream()
                .map(this::createSortOrder)
                .toList();

        return Sort.by(orders);
    }

    private Sort.Order createSortOrder(String value) {
        validationService.validateSortFormat(value);

        String[] parts = value.split(SORT_SEPARATOR);

        String field = parts[0].trim();

        validationService.validateSortField(field, ALLOWED_SORT_FIELDS);

        String sortField = mapSortField(field);

        Sort.Direction direction = Sort.Direction.fromString(parts[1].trim());

        return new Sort.Order(direction, sortField);
    }

    private String mapSortField(String field) {
        if (field.equals(EXECUTOR_FIELD)) {
            return EXECUTOR_FIELD + "." + EXECUTOR_NAME_PATH;
        }

        return field;
    }

    private Specification<Task> buildSpecification(TaskSearchDto criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (Objects.isNull(criteria)) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            addIdPredicate(criteria.id(), root, cb, predicates);
            addTextPredicate(criteria.title(), TITLE_FIELD, false, root, cb, predicates);
            addTextPredicate(criteria.status(), STATUS_FIELD, true, root, cb, predicates);
            addDatePredicate(criteria.createdAt(), CREATED_AT_FIELD, root, cb, predicates);
            addDatePredicate(criteria.lastModifiedAt(), LAST_MODIFIED_AT_FIELD, root, cb, predicates);
            addTextPredicate(criteria.executor(), EXECUTOR_FIELD, false, root, cb, predicates);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void addIdPredicate(Long id, Root<Task> root, CriteriaBuilder cb, List<Predicate> predicates) {
        if (Objects.nonNull(id)) {
            predicates.add(cb.equal(root.get(ID_FIELD), id));
        }
    }

    private void addTextPredicate(String value, String field, boolean trim, Root<Task> root,
                                  CriteriaBuilder cb, List<Predicate> predicates) {
        if (hasText(value)) {
            String searchValue = trim ? value.trim() : value;

            Expression<String> fieldAsString;

            if (EXECUTOR_FIELD.equals(field)) {
                fieldAsString = root.get(EXECUTOR_FIELD).get(EXECUTOR_NAME_PATH);
            } else if (STATUS_FIELD.equals(field)) {
                fieldAsString = root.get(field).as(String.class);
            } else {
                fieldAsString = root.get(field);
            }

            predicates.add(cb.like(cb.lower(fieldAsString), searchValue.toLowerCase() + LIKE_PATTERN));
        }
    }

    private void addDatePredicate(String value, String field, Root<Task> root,
                                  CriteriaBuilder cb, List<Predicate> predicates) {
        if (hasText(value)) {
            Expression<String> dateAsString = cb.function(
                    TO_CHAR_FUNCTION,
                    String.class,
                    cb.function(TIMEZONE_FUNCTION, LocalDateTime.class, cb.literal(UTC_TIME_ZONE), root.get(field)),
                    cb.literal(SQL_DATE_FORMAT)
            );

            predicates.add(cb.like(dateAsString, LIKE_PATTERN + value.trim() + LIKE_PATTERN));
        }
    }

    private boolean hasText(String value) {
        return Objects.nonNull(value) && !value.isBlank();
    }
}
