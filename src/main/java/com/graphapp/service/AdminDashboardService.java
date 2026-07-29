package com.graphapp.service;

import com.graphapp.dto.AdminDashboardStats;
import com.graphapp.dto.TestCaseResult;

import java.util.List;
import java.util.Map;

public interface AdminDashboardService {
    AdminDashboardStats getStats();

    List<Map<String, Object>> getAlgorithmSubmissionStats();

    List<TestCaseResult> runAlgorithmTests(Long id);
}
