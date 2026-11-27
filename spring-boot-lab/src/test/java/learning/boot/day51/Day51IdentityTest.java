package learning.boot.day51;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class Day51IdentityTest {
    @Autowired private MockMvc mvc;
    @Test void missingAndUnknownCredentialsAreRejected() throws Exception {
        mvc.perform(get("/api/day51/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/day51/me").header("Authorization", "Bearer fake"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }
    @Test void identityComesFromServerMapping() throws Exception {
        mvc.perform(get("/api/day51/me?teacherId=10002&role=admin").header("Authorization", "Bearer day51-alice")
                .header("X-Teacher-Id", "10002")).andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherId").value(10001));
    }
    @Test void ownDataIsAllowedButOtherTeacherIsDenied() throws Exception {
        mvc.perform(get("/api/day51/teachers/10001").header("Authorization", "Bearer day51-alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("张老师"));
        mvc.perform(get("/api/day51/teachers/10002?role=admin").header("Authorization", "Bearer day51-alice"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.name").doesNotExist());
    }
    @Test void consecutiveRequestsDoNotShareIdentity() throws Exception {
        mvc.perform(get("/api/day51/me").header("Authorization", "Bearer day51-alice"))
                .andExpect(jsonPath("$.teacherId").value(10001));
        mvc.perform(get("/api/day51/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/day51/teachers/10002").header("Authorization", "Bearer day51-bob"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("李老师"));
    }
    @Test void oldPublicLessonIsUnaffected() throws Exception {
        mvc.perform(get("/api/lesson")).andExpect(status().isOk());
    }
}
