package learning.boot.day52;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("local")
class Day59ContractTest {
 @Autowired MockMvc mvc;
 @Test void rejectsUnsafePageSortAndUnauthorizedId() throws Exception {
  mvc.perform(get("/api/day59/teachers?page=0").header("Authorization","Bearer day52-admin")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/day59/teachers?pageSize=101").header("Authorization","Bearer day52-admin")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/day59/teachers?sort=teacher_name").header("Authorization","Bearer day52-admin")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/day59/teachers?teacherId=10002").header("Authorization","Bearer day52-alice")).andExpect(jsonPath("$.total").value(0));
  mvc.perform(get("/api/day59/teachers").header("Authorization","Bearer unknown")).andExpect(status().isUnauthorized());
 }
 @Test void acceptsKnownContractAndIgnoresNoUnknownFieldsInQuery() throws Exception {
  mvc.perform(get("/api/day59/teachers?sort=id&page=1&pageSize=2&role=admin").header("Authorization","Bearer day52-admin"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.records",hasSize(3)));
 }
}
