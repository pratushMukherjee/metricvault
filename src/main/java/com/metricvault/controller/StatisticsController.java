package com.metricvault.controller;

import com.metricvault.model.StatisticsResponse;
import com.metricvault.service.StatisticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for real-time statistics retrieval.
 * The GET /statistics endpoint returns O(1) aggregated statistics
 * over the last 60-second sliding window.
 */
@RestController
@RequestMapping("/api/v1/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /**
     * GET /api/v1/statistics — Return aggregated statistics for the last 60 seconds.
     * All monetary values are serialized as strings to preserve BigDecimal precision.
     */
    @GetMapping
    public ResponseEntity<StatisticsResponse> getStatistics() {
        return ResponseEntity.ok(statisticsService.getStatistics());
    }
}
