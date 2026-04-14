package com.ragops;

import com.ragops.controller.HealthController;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {

    @Test
    void healthEndpointReturns200() {
        HealthController controller = new HealthController();
        ResponseEntity<Map<String, String>> response = controller.health();

        assertEquals(200, response.getStatusCode().value());
        assertEquals("ok", response.getBody().get("status"));
    }
}


// package com.ragops;

// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.test.context.DynamicPropertyRegistry;
// import org.springframework.test.context.DynamicPropertySource;
// import org.testcontainers.containers.PostgreSQLContainer;
// import org.testcontainers.junit.jupiter.Container;
// import org.testcontainers.junit.jupiter.Testcontainers;
// import org.springframework.test.web.servlet.MockMvc;

// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// @SpringBootTest
// @AutoConfigureMockMvc
// @Testcontainers
// class HealthControllerTest {

//     @Container
//     static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg17")
//             .withDatabaseName("ragops")
//             .withUsername("ragops")
//             .withPassword("ragops");

//     @DynamicPropertySource
//     static void configureProperties(DynamicPropertyRegistry registry) {
//         registry.add("spring.datasource.url", postgres::getJdbcUrl);
//         registry.add("spring.datasource.username", postgres::getUsername);
//         registry.add("spring.datasource.password", postgres::getPassword);
//         // disable Ollama for tests — no model server needed
//         registry.add("spring.ai.ollama.base-url", () -> "http://localhost:11434");
//     }

//     @Autowired
//     MockMvc mockMvc;

//     @Test
//     void healthEndpointReturns200() throws Exception {
//         mockMvc.perform(get("/health"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.status").value("ok"));
//     }

//     @Test
//     void actuatorHealthReturns200() throws Exception {
//         mockMvc.perform(get("/actuator/health"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.status").value("UP"));
//     }
// }
