package com.enterprise.spending.award_processor_service.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests the HTTP layer only. @WebMvcTest starts just the controller (no database, no Kafka),
// and @MockitoBean replaces the service with a fake we control.
@WebMvcTest(VendorController.class)
class VendorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VendorQueryService vendorQueryService;

    @Test
    void listVendors_returnsJsonArray() throws Exception {
        VendorSummary adams = new VendorSummary("HV9FBNEWXMY9", "ADAMS AND ASSOCIATES INC", 60, "MEDIUM",
                "Department of Labor", 100.0, 1, new BigDecimal("2033112263"), false, LocalDateTime.now());
        when(vendorQueryService.listVendors()).thenReturn(List.of(adams));

        mockMvc.perform(get("/api/vendors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vendorName").value("ADAMS AND ASSOCIATES INC"))
                .andExpect(jsonPath("$[0].riskTier").value("MEDIUM"));
    }

    @Test
    void getVendor_returns404WhenUnknown() throws Exception {
        when(vendorQueryService.findVendor("NOPE")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/vendors/NOPE"))
                .andExpect(status().isNotFound());
    }
}