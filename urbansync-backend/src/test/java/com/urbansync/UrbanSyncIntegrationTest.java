package com.urbansync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.urbansync.dto.AiPredictionResult;
import com.urbansync.service.PotholeAiGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UrbanSyncIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PotholeAiGateway potholeAiGateway;

    private static final byte[] VALID_PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    private static final byte[] VALID_JPEG_BYTES = new byte[]{
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46
    };

    @BeforeEach
    void resetMocks() {
        reset(potholeAiGateway);
    }

    @Test
    void jwtAuthenticationAndRoleAuthorizationWorkCorrectly() throws Exception {
        // 1. Register new citizen
        String registerJson = """
                {
                  "name": "Rohan Das",
                  "email": "rohan.das@urbansync.com",
                  "contact": "9876501234",
                  "address": "Khandagiri, Bhubaneswar",
                  "password": "password123"
                }
                """;

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("user"))
                .andExpect(jsonPath("$.user.contact").value("+919876501234"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();

        String citizenToken = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Unauthenticated access to protected route returns 401
        mockMvc.perform(get("/api/grievances/my"))
                .andExpect(status().isUnauthorized());

        // 3. Citizen cannot access Admin endpoint -> 403
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        // 4. Wrong password fails login -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "rohan.das@urbansync.com", "password": "wrongpassword"}
                                """))
                .andExpect(status().isUnauthorized());

        // 5. Citizen updates own profile via JWT
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Rohan Kumar Das",
                                  "email": "rohan.das@urbansync.com",
                                  "contact": "+919876501234",
                                  "address": "Nayapalli, Bhubaneswar"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rohan Kumar Das"))
                .andExpect(jsonPath("$.address").value("Nayapalli, Bhubaneswar"));
    }

    @Test
    void localImageStorageAssignsUniqueIdsAndRejectsInvalidFiles() throws Exception {
        String citizenToken = loginAs("citizen@urbansync.com", "user1234");

        MockMultipartFile imageFile = new MockMultipartFile(
                "file", "pothole-road.png", "image/png", VALID_PNG_BYTES
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/images/upload")
                        .file(imageFile)
                        .param("purpose", "GRIEVANCE_BEFORE")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageId").isNotEmpty())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andReturn();

        JsonNode uploadJson = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        String imageId = uploadJson.get("imageId").asText();
        assertThat(imageId).startsWith("IMG-");

        // Fetch stored image bytes directly from local storage endpoint
        mockMvc.perform(get("/api/images/" + imageId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(VALID_PNG_BYTES));

        // Reject spoofed / invalid content
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.jpg", "image/jpeg", "NOT_AN_IMAGE".getBytes()
        );
        mockMvc.perform(multipart("/api/images/upload")
                        .file(badFile)
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void potholeDepartmentInvokesAiAndStoresResultWhileOtherDepartmentSkipsAiDirectly() throws Exception {
        String citizenToken = loginAs("citizen@urbansync.com", "user1234");

        when(potholeAiGateway.predict(any(byte[].class), anyString(), anyString()))
                .thenReturn(new AiPredictionResult(78, "High", 3));

        // Case A: Pothole department (DEPT-101) -> image stored locally, uploaded to AI module, result stored
        MockMultipartFile potholePhoto = new MockMultipartFile(
                "image", "crater.jpg", "image/jpeg", VALID_JPEG_BYTES
        );

        MvcResult potholeRes = mockMvc.perform(multipart("/api/grievances")
                        .file(potholePhoto)
                        .param("departmentId", "DEPT-101")
                        .param("category", "Road Pothole")
                        .param("location", "Master Canteen Square, Bhubaneswar")
                        .param("coordinates", "20.2689, 85.8431")
                        .param("description", "Large pothole near traffic signal")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.beforeImageId").isNotEmpty())
                .andExpect(jsonPath("$.aiEvaluated").value(true))
                .andExpect(jsonPath("$.aiStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.aiScore").value(78))
                .andExpect(jsonPath("$.aiSeverityLevel").value("High"))
                .andExpect(jsonPath("$.aiPotholeCount").value(3))
                .andReturn();

        String potholeGrievanceId = objectMapper.readTree(potholeRes.getResponse().getContentAsString()).get("id").asText();
        verify(potholeAiGateway, times(1)).predict(any(byte[].class), anyString(), eq("image/jpeg"));

        // Verify AI analysis log was also stored
        mockMvc.perform(get("/api/ai/logs/" + potholeGrievanceId)
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].aiInvoked").value(true))
                .andExpect(jsonPath("$[0].score").value(78))
                .andExpect(jsonPath("$[0].severityLevel").value("High"));

        reset(potholeAiGateway);

        // Case B: Non-pothole department (DEPT-102 Street Lighting) -> must NOT invoke AI module
        MockMultipartFile streetlightPhoto = new MockMultipartFile(
                "image", "streetlight.png", "image/png", VALID_PNG_BYTES
        );

        mockMvc.perform(multipart("/api/grievances")
                        .file(streetlightPhoto)
                        .param("departmentId", "DEPT-102")
                        .param("category", "Broken Streetlight")
                        .param("location", "Unit 9 Main Road")
                        .param("description", "Streetlight pole not glowing")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.beforeImageId").isNotEmpty())
                .andExpect(jsonPath("$.aiEvaluated").value(false))
                .andExpect(jsonPath("$.aiStatus").value("SKIPPED_NON_POTHOLE_DEPARTMENT"))
                .andExpect(jsonPath("$.aiScore").isEmpty())
                .andExpect(jsonPath("$.aiMessage").value(org.hamcrest.Matchers.containsString("only enabled for the Pothole department")));

        // Case C: Direct AI endpoint called for non-pothole department -> replies directly without calling AI module
        MockMultipartFile directSanitationPhoto = new MockMultipartFile(
                "file", "garbage.png", "image/png", VALID_PNG_BYTES
        );

        mockMvc.perform(multipart("/api/ai/analyze")
                        .file(directSanitationPhoto)
                        .param("departmentId", "DEPT-103")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiInvoked").value(false))
                .andExpect(jsonPath("$.status").value("SKIPPED_NON_POTHOLE_DEPARTMENT"))
                .andExpect(jsonPath("$.imageId").isNotEmpty())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("without sending the image to the AI module")));

        verifyNoInteractions(potholeAiGateway);
    }

    @Test
    void fullFourPhaseGrievanceLifecycleAndAdminDepartmentSafetyWork() throws Exception {
        String citizenToken = loginAs("citizen@urbansync.com", "user1234");
        String deptToken = loginAs("roads.dept@urbansync.com", "dept1234");
        String adminToken = loginAs("admin@urbansync.com", "admin1234");

        when(potholeAiGateway.predict(any(byte[].class), anyString(), anyString()))
                .thenReturn(new AiPredictionResult(45, "Moderate", 1));

        // 1. Lodge grievance
        MockMultipartFile beforePhoto = new MockMultipartFile(
                "image", "before.png", "image/png", VALID_PNG_BYTES
        );
        MvcResult createRes = mockMvc.perform(multipart("/api/grievances")
                        .file(beforePhoto)
                        .param("location", "CRP Square Service Road")
                        .param("description", "Asphalt cave-in near bus stop")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Submitted"))
                .andReturn();

        String grievanceId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // 2. Department accepts and assigns contractor
        mockMvc.perform(post("/api/grievances/" + grievanceId + "/accept")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contractorId": "CON-101", "remark": "Mobilizing repair team"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Accepted"))
                .andExpect(jsonPath("$.contractorName").value("Kalinga Roadways & Infra Pvt. Ltd."));

        // 3. Department marks In Progress
        mockMvc.perform(post("/api/grievances/" + grievanceId + "/in-progress")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"remark": "Road milling and hot-mix filling started"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("In Progress"));

        // 4. Department uploads proof photo and resolves
        MockMultipartFile afterPhoto = new MockMultipartFile(
                "image", "restored.jpg", "image/jpeg", VALID_JPEG_BYTES
        );
        mockMvc.perform(multipart("/api/grievances/" + grievanceId + "/resolve")
                        .file(afterPhoto)
                        .param("remark", "Road patched and compacted")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Resolved"))
                .andExpect(jsonPath("$.resolutionImageId").isNotEmpty())
                .andExpect(jsonPath("$.timeline.length()").value(4));

        // 5. Public tracking endpoint shows all 4 phases and photo URLs without exposing citizenContact
        mockMvc.perform(get("/api/grievances/track/" + grievanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Resolved"))
                .andExpect(jsonPath("$.citizenContact").isEmpty())
                .andExpect(jsonPath("$.beforePhoto").isNotEmpty())
                .andExpect(jsonPath("$.resolutionPhoto").isNotEmpty());

        // 6. Admin creates a new department (aiEnabled=false) with login password and tests dept login + scoping
        MvcResult deptCreate = mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Urban Drainage Cell",
                                  "category": "Stormwater Drains",
                                  "head": "Suresh Rout",
                                  "email": "drainage.dept@urbansync.com",
                                  "password": "drainage123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.aiEnabled").value(false))
                .andExpect(jsonPath("$.isPrimaryRoads").value(false))
                .andReturn();

        String newDeptId = objectMapper.readTree(deptCreate.getResponse().getContentAsString()).get("id").asText();

        // Newly added department head can sign in immediately and only sees their own department's queue (0 initially)
        String drainageToken = loginAs("drainage.dept@urbansync.com", "drainage123");
        mockMvc.perform(get("/api/grievances")
                        .header("Authorization", "Bearer " + drainageToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Drainage department cannot manage a Roads & Pothole department grievance -> 403 Forbidden
        mockMvc.perform(post("/api/grievances/URB-2026-1003/reject")
                        .header("Authorization", "Bearer " + drainageToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"remark": "Not my department"}
                                """))
                .andExpect(status().isForbidden());

        // Admin cannot delete primary Pothole department -> 409
        mockMvc.perform(delete("/api/departments/DEPT-101")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Admin can delete idle newly added department -> 200 (also removes its login user)
        mockMvc.perform(delete("/api/departments/" + newDeptId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void duplicateWithin200mRejectsActiveAndAllowsWhenAllPreviousCompleted() throws Exception {
        String citizenToken = loginAs("citizen@urbansync.com", "user1234");
        String deptToken = loginAs("roads.dept@urbansync.com", "dept1234");

        when(potholeAiGateway.predict(any(byte[].class), anyString(), anyString()))
                .thenReturn(new AiPredictionResult(62, "Moderate", 2));

        // 1. Seeded URB-2026-1001 is IN_PROGRESS at (20.28150, 85.84210).
        // Submitting ~55m away (20.28200, 85.84210) must be rejected with 409 Conflict without calling AI.
        MockMultipartFile nearActivePhoto = new MockMultipartFile(
                "image", "dup.jpg", "image/jpeg", VALID_JPEG_BYTES
        );
        mockMvc.perform(multipart("/api/grievances")
                        .file(nearActivePhoto)
                        .param("departmentId", "DEPT-101")
                        .param("category", "Road Pothole")
                        .param("location", "Janpath Near Ram Mandir")
                        .param("coordinates", "20.28200, 85.84210")
                        .param("description", "Duplicate report near active pothole")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("URB-2026-1001")));

        verifyNoInteractions(potholeAiGateway);

        // 2. Seeded URB-2026-1002 is RESOLVED at (20.29980, 85.82240).
        // Submitting ~12m away (20.29990, 85.82245) must succeed and return the tracking message.
        MockMultipartFile afterResolvedPhoto = new MockMultipartFile(
                "image", "reopened.jpg", "image/jpeg", VALID_JPEG_BYTES
        );
        MvcResult createdAfterResolved = mockMvc.perform(multipart("/api/grievances")
                        .file(afterResolvedPhoto)
                        .param("departmentId", "DEPT-101")
                        .param("category", "Road Pothole")
                        .param("location", "Jaydev Vihar Main Stretch")
                        .param("coordinates", "20.29990, 85.82245")
                        .param("description", "New pothole formed near previously resolved spot")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Complaint registered successfully. Your tracking ID is URB-")))
                .andReturn();

        String secondId = objectMapper.readTree(createdAfterResolved.getResponse().getContentAsString()).get("id").asText();

        // 3. Now TWO complaints exist within 200m of (20.29985, 85.82242): one RESOLVED + one SUBMITTED.
        // Because at least one is still active, a new complaint here must be rejected (409 Conflict).
        mockMvc.perform(post("/api/grievances")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": "DEPT-101",
                                  "category": "Road Pothole",
                                  "location": "Jaydev Vihar Service Lane",
                                  "coordinates": "20.29985, 85.82242",
                                  "description": "Another report while one nearby is still open"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString(secondId)));

        // 4. Complete the second complaint (Accepted -> In Progress -> Resolved)
        mockMvc.perform(post("/api/grievances/" + secondId + "/accept")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contractorId": "CON-101", "remark": "Team assigned"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/grievances/" + secondId + "/in-progress")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"remark": "Patching underway"}
                                """))
                .andExpect(status().isOk());
        MockMultipartFile proofPhoto = new MockMultipartFile(
                "image", "proof.png", "image/png", VALID_PNG_BYTES
        );
        mockMvc.perform(multipart("/api/grievances/" + secondId + "/resolve")
                        .file(proofPhoto)
                        .param("remark", "Repaired")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk());

        // 5. Now ALL previous complaints within 200m are RESOLVED -> new complaint is allowed and registered!
        mockMvc.perform(post("/api/grievances")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": "DEPT-101",
                                  "category": "Road Pothole",
                                  "location": "Jaydev Vihar Service Lane",
                                  "coordinates": "20.29985, 85.82242",
                                  "description": "Fresh pothole after both previous complaints were resolved"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Complaint registered successfully. Your tracking ID is URB-")));
    }

    private String loginAs(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"email": "%s", "password": "%s"}
                                """, email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
