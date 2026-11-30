package learning.boot.day52;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("local")
class Day60MatrixTest {
 @Autowired MockMvc mvc;
 @Test void matrixTeacherAdminAndFailures() throws Exception {
  mvc.perform(get("/api/day53/teachers").header("Authorization","Bearer day52-alice")).andExpect(status().isOk());
  mvc.perform(get("/api/day53/teachers").header("Authorization","Bearer day52-admin")).andExpect(status().isOk());
  mvc.perform(get("/api/day53/teachers/10002").header("Authorization","Bearer day52-alice")).andExpect(status().isForbidden());
  mvc.perform(get("/api/day53/teachers/99999").header("Authorization","Bearer day52-admin")).andExpect(status().isNotFound());
  mvc.perform(get("/api/day53/teachers/export")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/day54/teachers").header("Authorization","Bearer day54-error")).andExpect(status().isServiceUnavailable());
 }
}
