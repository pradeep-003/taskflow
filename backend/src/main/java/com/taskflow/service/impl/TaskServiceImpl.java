package com.taskflow.service.impl;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.request.UpdateTaskStatusRequest;
import com.taskflow.dto.response.PageResponse;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.entity.Task;
import com.taskflow.entity.User;
import com.taskflow.enums.TaskPriority;
import com.taskflow.enums.TaskStatus;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.TaskService;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TaskServiceImpl implements TaskService {
    private static final Set<String> SORTABLE_FIELDS = Set.of("title", "description", "status", "priority", "dueDate", "createdAt", "updatedAt");
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskRepository taskRepository, UserRepository userRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional
    public TaskResponse create(String email, CreateTaskRequest request) {
        User user = findUser(email);
        Task task = new Task(request.title().trim(), request.description(), request.status(), request.priority(), request.dueDate(), user);
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> getAll(String email, String search, TaskStatus status, TaskPriority priority,
                                             int page, int size, String sortBy, String sortDirection) {
        User user = findUser(email);
        if (page < 0) throw new IllegalArgumentException("Page must be zero or greater");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Size must be between 1 and 100");
        if (!SORTABLE_FIELDS.contains(sortBy)) throw new IllegalArgumentException("sortBy is not an approved task field");
        Sort.Direction direction = Sort.Direction.fromOptionalString(sortDirection)
                .orElseThrow(() -> new IllegalArgumentException("sortDirection must be asc or desc"));

        Specification<Task> specification = (root, query, criteriaBuilder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(criteriaBuilder.equal(root.get("user").get("id"), user.getId()));
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)));
            }
            if (status != null) predicates.add(criteriaBuilder.equal(root.get("status"), status));
            if (priority != null) predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
        Page<TaskResponse> tasks = taskRepository.findAll(specification, PageRequest.of(page, size, Sort.by(direction, sortBy))).map(taskMapper::toResponse);
        return PageResponse.from(tasks);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getById(String email, Long taskId) { return taskMapper.toResponse(findTaskForUser(taskId, findUser(email))); }

    @Override
    @Transactional
    public TaskResponse update(String email, Long taskId, UpdateTaskRequest request) {
        Task task = findTaskForUser(taskId, findUser(email));
        task.update(request.title().trim(), request.description(), request.status(), request.priority(), request.dueDate());
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Override
    @Transactional
    public TaskResponse updateStatus(String email, Long taskId, UpdateTaskStatusRequest request) {
        Task task = findTaskForUser(taskId, findUser(email));
        task.setStatus(request.status());
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Override
    @Transactional
    public void delete(String email, Long taskId) { taskRepository.delete(findTaskForUser(taskId, findUser(email))); }

    private User findUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Task findTaskForUser(Long taskId, User user) {
        return taskRepository.findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }
}
