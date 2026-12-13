package com.BlueMoon.backend.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class ResidentCccdIntegrationTest {
    private static final String ENDPOINT = "/api/admin/residents";
    private static final String DUPLICATE_MESSAGE = "Số CCCD đã được sử dụng cho hồ sơ cư dân khác.";

    @Autowired JdbcTemplate jdbc;
    @Autowired ResidentController residents;

    private MockMvc mvc;
    private long apartmentId;
    private String firstCccd;
    private String secondCccd;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(residents).build();
        String fixture = UUID.randomUUID().toString().substring(0, 8);
        firstCccd = "CCCD-A-" + fixture;
        secondCccd = "CCCD-B-" + fixture;
        jdbc.update("""
                INSERT INTO apartments (apartment_code, floor, area, status)
                VALUES (?, 1, 60, 'OCCUPIED')
                """, "CCCD-" + fixture);
        apartmentId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void rejectsASecondResidentWithTheSameCccd() throws Exception {
        createResident("Cư dân thứ nhất", firstCccd);
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                .content(payload("Cư dân thứ hai", " " + firstCccd + " ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DUPLICATE_MESSAGE));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM residents WHERE cccd = ?", Integer.class, firstCccd))
                .isEqualTo(1);
    }

    @Test
    void allowsEditingOwnCccdButRejectsUsingAnotherResidentsCccd() throws Exception {
        createResident("Cư dân thứ nhất", firstCccd);
        createResident("Cư dân thứ hai", secondCccd);
        long id = jdbc.queryForObject("SELECT id FROM residents WHERE cccd = ?", Long.class, secondCccd);

        mvc.perform(put(ENDPOINT + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(payload("Tên sau khi sửa", secondCccd)))
                .andExpect(status().isOk());

        mvc.perform(put(ENDPOINT + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(payload("Tên không được lưu", firstCccd)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DUPLICATE_MESSAGE));

        assertThat(jdbc.queryForObject("SELECT full_name FROM residents WHERE id = ?", String.class, id))
                .isEqualTo("Tên sau khi sửa");
        assertThat(jdbc.queryForObject("SELECT cccd FROM residents WHERE id = ?", String.class, id))
                .isEqualTo(secondCccd);
    }

    private void createResident(String name, String cccd) throws Exception {
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(payload(name, cccd)))
                .andExpect(status().isCreated());
    }

    private String payload(String name, String cccd) {
        return """
                {"apartmentId": %d, "fullName": "%s", "dateOfBirth": "1990-01-01", "cccd": "%s",
                 "gender": "Nam", "relationship": "Chủ hộ", "residenceStatus": "PERMANENT"}
                """.formatted(apartmentId, name, cccd);
    }
}
