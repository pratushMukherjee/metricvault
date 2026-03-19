package com.metricvault.controller;

import com.metricvault.model.StatisticsResponse;
import com.metricvault.service.StatisticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for StatisticsController using MockMvc.
 * Verifies that statistics are returned with correct JSON structure
 * and that monetary values are serialized as strings.
 */
@WebMvcTest(StatisticsController.class)
class StatisticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StatisticsService statisticsService;

    @Test
    void shouldReturnStatistics() throws Exception {
        StatisticsResponse response = StatisticsResponse.of(
                5,
                new BigDecimal("500.00"),
                new BigDecimal("100.00"),
                new BigDecimal("10.00"),
                new BigDecimal("200.00")
        );
        when(statisticsService.getStatistics()).thenReturn(response);

        mockMvc.perform(get("/api/v1/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5))
                .andExpect(jsonPath("$.sum").value("500.00"))
                .andExpect(jsonPath("$.avg").value("100.00"))
                .andExpect(jsonPath("$.min").value("10.00"))
                .andExpect(jsonPath("$.max").value("200.00"));
    }

    @Test
    void shouldReturnEmptyStatisticsWhenNoData() throws Exception {
        when(statisticsService.getStatistics()).thenReturn(StatisticsResponse.empty());

        mockMvc.perform(get("/api/v1/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.sum").value("0.00"))
                .andExpect(jsonPath("$.avg").value("0.00"))
                .andExpect(jsonPath("$.min").value("0.00"))
                .andExpect(jsonPath("$.max").value("0.00"));
    }
}
