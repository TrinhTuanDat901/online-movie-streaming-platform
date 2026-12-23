package com.movieplatform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class MoviePlatformIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicHomepageAndCatalogWorkWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/v1/public/homepage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.heroBanners").isNotEmpty())
                .andExpect(jsonPath("$.result.carousels").isNotEmpty());

        mockMvc.perform(get("/api/v1/films/autocomplete").param("keyword", "sai gon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].slug").value("dem-sai-gon-khong-ngu"));

        mockMvc.perform(get("/api/v1/films/dem-sai-gon-khong-ngu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.viTitle").value("Đêm Sài Gòn Không Ngủ"))
                .andExpect(jsonPath("$.result.ageRating").value("16+"))
                .andExpect(jsonPath("$.result.hasActiveStream").value(true));
    }

    @Test
    void cursorPaginationNavigatesNextAndPrevWithZeroOverlapAndPageSize20() throws Exception {
        // Page 1: default size = 20 from system_settings.default_page_size
        MvcResult page1Res = mockMvc.perform(get("/api/v1/films").param("sort", "views"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.size").value(20))
                .andExpect(jsonPath("$.result.hasNext").value(true))
                .andExpect(jsonPath("$.result.hasPrevious").value(false))
                .andExpect(jsonPath("$.result.nextCursor").isString())
                .andReturn();

        JsonNode p1 = objectMapper.readTree(page1Res.getResponse().getContentAsString()).path("result");
        assertThat(p1.path("prevCursor").isNull() || p1.path("prevCursor").isMissingNode()).isTrue();
        List<String> page1Ids = extractIds(p1.path("items"));
        assertThat(page1Ids).hasSize(20);
        String nextCursor = p1.path("nextCursor").asText();
        assertThat(nextCursor).doesNotContain("=", "+", "/");

        // Page 2 via NEXT cursor
        MvcResult page2Res = mockMvc.perform(get("/api/v1/films")
                        .param("sort", "views")
                        .param("cursor", nextCursor)
                        .param("direction", "NEXT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.size").value(20))
                .andExpect(jsonPath("$.result.hasPrevious").value(true))
                .andExpect(jsonPath("$.result.prevCursor").isString())
                .andReturn();

        JsonNode p2 = objectMapper.readTree(page2Res.getResponse().getContentAsString()).path("result");
        List<String> page2Ids = extractIds(p2.path("items"));
        assertThat(page2Ids).isNotEmpty();

        // Zero overlap between page 1 and page 2
        Set<String> union = new HashSet<>(page1Ids);
        union.addAll(page2Ids);
        assertThat(union).hasSize(page1Ids.size() + page2Ids.size());

        // Navigate back to Page 1 via PREV cursor -> exact same 20 IDs in exact same order
        String prevCursor = p2.path("prevCursor").asText();
        MvcResult backTo1Res = mockMvc.perform(get("/api/v1/films")
                        .param("sort", "views")
                        .param("cursor", prevCursor)
                        .param("direction", "PREV"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.hasPrevious").value(false))
                .andExpect(jsonPath("$.result.hasNext").value(true))
                .andReturn();

        JsonNode backTo1 = objectMapper.readTree(backTo1Res.getResponse().getContentAsString()).path("result");
        List<String> backIds = extractIds(backTo1.path("items"));
        assertThat(backIds).containsExactlyElementsOf(page1Ids);

        // Size clamping: size > 50 clamped to 50, size <= 0 falls back to 20
        mockMvc.perform(get("/api/v1/films").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.size").value(50));

        mockMvc.perform(get("/api/v1/films").param("size", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.size").value(20));

        // Invalid cursor or mismatched sort key -> HTTP 400
        mockMvc.perform(get("/api/v1/films").param("cursor", "broken_cursor"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/films").param("sort", "rating").param("cursor", nextCursor))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ageRatingFiltersAndNormalizesLabels() throws Exception {
        for (String expectedLabel : List.of("Mọi độ tuổi", "13+", "16+", "18+")) {
            MvcResult res = mockMvc.perform(get("/api/v1/films").param("ageRating", expectedLabel))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode items = objectMapper.readTree(res.getResponse().getContentAsString())
                    .path("result").path("items");
            assertThat(items.size()).isGreaterThan(0);
            for (JsonNode item : items) {
                assertThat(item.path("ageRating").asText()).isEqualTo(expectedLabel);
            }
        }
    }

    @Test
    void rbacEnforcesCustomerAndStaffBoundariesAndCursorContracts() throws Exception {
        // Guest blocked on protected member endpoint
        mockMvc.perform(get("/api/v1/favorites"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));

        // Login as Customer
        MvcResult custLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@phimbui.vn\",\"password\":\"Customer@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String customerToken = objectMapper.readTree(custLogin.getResponse().getContentAsString())
                .path("result").path("accessToken").asText();
        assertThat(customerToken).isNotBlank();

        // Customer /me, /favorites, /watch-history cursor responses
        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.role").value("CUSTOMER"));

        mockMvc.perform(get("/api/v1/favorites").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items").isArray())
                .andExpect(jsonPath("$.result.hasPrevious").value(false));

        mockMvc.perform(get("/api/v1/watch-history").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items").isArray());

        // Customer receives 403 Forbidden on /api/v1/staff/** (BR-AA-04)
        mockMvc.perform(get("/api/v1/staff/dashboard/kpis").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));

        // Login as Staff
        MvcResult staffLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"staff@phimbui.vn\",\"password\":\"Staff@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String staffToken = objectMapper.readTree(staffLogin.getResponse().getContentAsString())
                .path("result").path("accessToken").asText();

        // Staff KPIs & cursor-paginated endpoints
        MvcResult kpiRes = mockMvc.perform(get("/api/v1/staff/dashboard/kpis")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(kpiRes.getResponse().getContentAsString()).path("result");
        assertThat(root.path("totalPublishedFilms").asLong()).isGreaterThanOrEqualTo(25L);
        assertThat(root.path("openIssueReports").asLong()).isGreaterThanOrEqualTo(2L);

        for (String staffEndpoint : List.of(
                "/api/v1/staff/films",
                "/api/v1/staff/customers",
                "/api/v1/staff/people",
                "/api/v1/staff/issue-reports",
                "/api/v1/staff/moderation/comments",
                "/api/v1/staff/audit-logs"
        )) {
            mockMvc.perform(get(staffEndpoint).header("Authorization", "Bearer " + staffToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.result.items").isArray())
                    .andExpect(jsonPath("$.result.size").value(20))
                    .andExpect(jsonPath("$.result.hasPrevious").value(false));
        }
    }

    private List<String> extractIds(JsonNode arrayNode) {
        List<String> ids = new ArrayList<>();
        for (JsonNode n : arrayNode) {
            ids.add(n.path("id").asText());
        }
        return ids;
    }
}
