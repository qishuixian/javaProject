package learning.boot.day52;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("local")
class Day52ScopeTest {
    @Autowired private MockMvc mvc;
    @Test void teacherAndAdminHaveDifferentScopes() throws Exception {
        mvc.perform(get("/api/day52/teachers").header("Authorization","Bearer day52-alice"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[*].id", contains(10001)));
        mvc.perform(get("/api/day52/teachers").header("Authorization","Bearer day52-admin"))
                .andExpect(jsonPath("$.total").value(3));
    }
    @Test void requestRoleCannotGrantScope() throws Exception {
        mvc.perform(get("/api/day52/teachers?role=admin&teacherId=10002")
                .header("Authorization","Bearer day52-alice").header("X-Role","admin"))
                .andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.records", hasSize(0)));
        mvc.perform(get("/api/day52/teachers/10002?role=admin").header("Authorization","Bearer day52-alice"))
                .andExpect(status().isForbidden());
    }
    @Test void adminCanNarrowScopeAndMissingDetailIs404() throws Exception {
        mvc.perform(get("/api/day52/teachers?teacherId=10002").header("Authorization","Bearer day52-admin"))
                .andExpect(jsonPath("$.records[*].id", contains(10002)));
        mvc.perform(get("/api/day52/teachers/99999").header("Authorization","Bearer day52-admin"))
                .andExpect(status().isNotFound());
    }
}
