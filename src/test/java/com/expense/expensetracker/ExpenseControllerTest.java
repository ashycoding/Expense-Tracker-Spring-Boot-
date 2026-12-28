package com.expense.expensetracker;

import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    @Test
    void rendersHomeAndEmptyDashboardWithStatus200() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ExpenseFlow")));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No spending data yet")));
    }

    @Test
    void rejectsInvalidExpenseOnMvcSaveForm() throws Exception {
        mockMvc.perform(post("/save")
                        .param("description", "")
                        .param("amount", "-5")
                        .param("category", "")
                        .param("date", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("form"))
                .andExpect(model().hasErrors());
    }

    @Test
    void returns404OnMissingExpenseEditPage() throws Exception {
        mockMvc.perform(get("/edit/999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    @Test
    void supportsFullRestApiCrudAndValidation() throws Exception {
        Expense payload = new Expense("Team lunch", new BigDecimal("750.50"), "Food", LocalDate.now());

        String createdJson = mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Team lunch"))
                .andExpect(jsonPath("$.amount").value(750.50))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(get("/api/expenses").param("keyword", "lunch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.totalElements").value(1));

        mockMvc.perform(get("/api/expenses/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(750.50));

        // Reject invalid REST payload
        Expense bad = new Expense("", new BigDecimal("-1"), "", null);
        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(delete("/api/expenses/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/expenses/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void deletesExpenseViaPostOnlyNotGet() throws Exception {
        Expense saved = expenseRepository.save(new Expense("Notebook", new BigDecimal("120.00"), "Education", LocalDate.now()));

        mockMvc.perform(get("/delete/" + saved.getId()))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(post("/delete/" + saved.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void exposesActuatorHealthEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
