package com.fixmycity.issue;

import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueLocationControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private PasswordEncoder encoder;

    @Test
    void issueCanIncludeValidatedCoordinatesAndAddress() throws Exception {
        UserAccount citizen = createCitizen();
        mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Damaged footpath",
                                  "description":"The footpath outside the library is damaged.",
                                  "categoryId":8,
                                  "location":{
                                    "latitude":16.3067,
                                    "longitude":80.4365,
                                    "address":"Main Road, Guntur",
                                    "landmark":"Near the public library"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.location.latitude").value(16.3067))
                .andExpect(jsonPath("$.location.longitude").value(80.4365))
                .andExpect(jsonPath("$.location.address").value("Main Road, Guntur"))
                .andExpect(jsonPath("$.location.landmark").value("Near the public library"));
    }

    @Test
    void issueRejectsCoordinatesOutsideGeographicBounds() throws Exception {
        UserAccount citizen = createCitizen();
        mockMvc.perform(post("/api/v1/issues")
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Damaged footpath",
                                  "description":"The footpath outside the library is damaged.",
                                  "categoryId":8,
                                  "location":{
                                    "latitude":120.0,
                                    "longitude":80.4365,
                                    "address":"Main Road, Guntur"
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['location.latitude']").exists());
    }

    private UserAccount createCitizen() {
        String email = "location-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount(
                "Location Citizen", email, encoder.encode("Strong-Password-123!"), UserRole.CITIZEN
        ));
    }
}
