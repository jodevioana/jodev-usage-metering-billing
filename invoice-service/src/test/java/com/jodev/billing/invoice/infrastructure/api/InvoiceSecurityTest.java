package com.jodev.billing.invoice.infrastructure.api;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jodev.billing.invoice.model.InvoiceLineItem;
import com.jodev.billing.invoice.model.InvoicePreview;
import com.jodev.billing.invoice.config.SecurityConfig;
import com.jodev.billing.invoice.config.SecurityProperties;
import com.jodev.billing.invoice.service.InvoicePreviewService;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = InvoiceController.class)
@Import(SecurityConfig.class)
@EnableConfigurationProperties(SecurityProperties.class)
@TestPropertySource(properties = {"security.basic.username=testuser", "security.basic.password=testpass"})
class InvoiceSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InvoicePreviewService invoicePreviewService;

    @Test
    void rejectsRequestsWithoutBasicAuth() throws Exception {
        mockMvc.perform(get("/invoice-preview").param("customerId", "cust-sec"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsRequestsWithValidBasicAuth() throws Exception {
        when(invoicePreviewService.generatePreview(
                        "cust-sec", null, LocalDate.EPOCH, LocalDate.of(3000, 1, 1)))
                .thenReturn(samplePreview());

        mockMvc.perform(get("/invoice-preview")
                        .with(httpBasic("testuser", "testpass"))
                        .param("customerId", "cust-sec"))
                .andExpect(status().isOk());
    }

    private InvoicePreview samplePreview() {
        return new InvoicePreview(
                "cust-sec",
                "v1",
                java.time.Instant.parse("2026-01-01T00:00:00Z"),
                List.of(new InvoiceLineItem("api_calls", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)),
                new BigDecimal("1.00"),
                "USD");
    }
}
