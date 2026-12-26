package com.taskflow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskFlowApplicationTests {
    private static final String PASSWORD = "ExamplePassword123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void contextLoads() { }

    @Test
    void registrationAndDuplicateEmailAreHandled() throws Exception {
        String email = email();
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                        "name", "Demo User", "email", email.toUpperCase(), "password", PASSWORD))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.email").value(email));

        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                        "name", "Other Name", "email", email, "password", PASSWORD))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists"));
    }

    @Test
    void loginAndIncorrectPasswordAreHandled() throws Exception {
        String email = email();
        register(email);
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                        "email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                        "email", email, "password", "WrongPassword123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireJwt() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void authenticatedUserCanCreateReadUpdateChangeStatusAndDeleteTask() throws Exception {
        String token = register(email());
        long taskId = create(token, "Original task", "Initial description", "TODO", "HIGH", LocalDate.now().plusDays(2));

        mockMvc.perform(get("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Original task"));

        mockMvc.perform(put("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(taskJson("Updated task", "Updated", "IN_PROGRESS", "MEDIUM", LocalDate.now().plusDays(3))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated task"));

        mockMvc.perform(patch("/api/v1/tasks/{id}/status", taskId).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(delete("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidTaskInputReturnsBadRequest() throws Exception {
        String token = register(email());
        mockMvc.perform(post("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "", "status", "TODO", "priority", "HIGH"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").value("Title is required"));
    }

    @Test
    void oneUserCannotReadUpdateOrDeleteAnotherUsersTask() throws Exception {
        String owner = register(email());
        String other = register(email());
        long taskId = create(owner, "Private task", "Only owner", "TODO", "LOW", LocalDate.now().plusDays(1));

        mockMvc.perform(get("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(other))).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(other)).contentType(MediaType.APPLICATION_JSON)
                        .content(taskJson("Hacked", "No", "TODO", "LOW", LocalDate.now())))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/tasks/{id}", taskId).header(HttpHeaders.AUTHORIZATION, bearer(other))).andExpect(status().isNotFound());
    }

    @Test
    void dashboardSearchAndFilteringWork() throws Exception {
        String token = register(email());
        create(token, "Buy milk", "Weekly groceries", "TODO", "LOW", LocalDate.now().minusDays(1));
        create(token, "Review backend", "Review pull request", "IN_PROGRESS", "HIGH", LocalDate.now().minusDays(2));
        create(token, "Completed report", "Archive", "COMPLETED", "MEDIUM", LocalDate.now().minusDays(3));

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(token)).param("search", "milk"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Buy milk"));
        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(token)).param("status", "IN_PROGRESS").param("priority", "HIGH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Review backend"));
        mockMvc.perform(get("/api/v1/dashboard/stats").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalTasks").value(3))
                .andExpect(jsonPath("$.todoTasks").value(1)).andExpect(jsonPath("$.inProgressTasks").value(1))
                .andExpect(jsonPath("$.completedTasks").value(1)).andExpect(jsonPath("$.overdueTasks").value(2));
    }

    private String register(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(Map.of(
                        "name", "Test User", "email", email, "password", PASSWORD))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }

    private long create(String token, String title, String description, String statusValue, String priority, LocalDate dueDate) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(taskJson(title, description, statusValue, priority, dueDate)))
                .andExpect(status().isCreated()).andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.path("id").asLong();
    }

    private String taskJson(String title, String description, String statusValue, String priority, LocalDate dueDate) throws Exception {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", title);
        values.put("description", description);
        values.put("status", statusValue);
        values.put("priority", priority);
        values.put("dueDate", dueDate);
        return json(values);
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
    private String email() { return "test-" + UUID.randomUUID() + "@example.com"; }
}
