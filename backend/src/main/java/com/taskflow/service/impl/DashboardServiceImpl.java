package com.taskflow.service.impl;

import com.taskflow.dto.response.DashboardResponse;
import com.taskflow.entity.User;
import com.taskflow.enums.TaskStatus;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.DashboardService;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardServiceImpl implements DashboardService {
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public DashboardServiceImpl(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getStatistics(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long userId = user.getId();
        return new DashboardResponse(
                taskRepository.countByUserId(userId),
                taskRepository.countByUserIdAndStatus(userId, TaskStatus.TODO),
                taskRepository.countByUserIdAndStatus(userId, TaskStatus.IN_PROGRESS),
                taskRepository.countByUserIdAndStatus(userId, TaskStatus.COMPLETED),
                taskRepository.countByUserIdAndStatusNotAndDueDateBefore(userId, TaskStatus.COMPLETED, LocalDate.now()));
    }
}
