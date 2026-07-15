package com.graphapp.service;

import com.graphapp.dto.AdminDashboardStats;

import java.util.List;
import java.util.Map;

public interface AdminDashboardService {
    AdminDashboardStats getStats();

    List<Map<String, Object>> getAlgorithmSubmissionStats();
}
