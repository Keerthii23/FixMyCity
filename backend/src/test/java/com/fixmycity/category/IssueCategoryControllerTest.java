package com.fixmycity.category;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueCategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void categoryCanBeRetrievedByCaseInsensitiveSlug() throws Exception {
        mockMvc.perform(get("/api/v1/categories/ROADS-POTHOLES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("roads-potholes"))
                .andExpect(jsonPath("$.name").isNotEmpty())
                .andExpect(jsonPath("$.description").isNotEmpty());
    }

    @Test
    void unknownOrInactiveCategorySlugReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/categories/not-a-real-category"))
                .andExpect(status().isNotFound());
    }

    @Test
    void categoryCatalogIsPublicAndContainsSeededOptionsInDisplayOrder() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].slug").value("roads-potholes"))
                .andExpect(jsonPath("$[7].slug").value("public-infrastructure"));
    }
}
