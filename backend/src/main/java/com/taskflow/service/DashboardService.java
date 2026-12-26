package com.taskflow.service;

import com.taskflow.dto.response.DashboardResponse;

public interface DashboardService {
    DashboardResponse getStatistics(String email);
}
