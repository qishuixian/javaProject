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
class Day53ConsistencyTest {
    @Autowired private MockMvc mvc;
    @Test void allEntrancesRequireCredentials() throws Exception {
        for (String suffix : new String[]{"", "/10001", "/candidates", "/export"}) {
            mvc.perform(get("/api/day53/teachers"+suffix)).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/day53/teachers"+suffix).header("Authorization","Bearer fake"))
                    .andExpect(status().isUnauthorized());
        }
    }
    @Test void teacherScopeIsConsistentAcrossAllEntrances() throws Exception {
        for (String person : new String[]{"alice", "bob"}) {
            int id = person.equals("alice") ? 10001 : 10002;
            int other = person.equals("alice") ? 10002 : 10001;
            String token = "Bearer day52-"+person;
            mvc.perform(get("/api/day53/teachers").header("Authorization",token))
                    .andExpect(jsonPath("$.records[*].id",contains(id))).andExpect(jsonPath("$.total").value(1));
            mvc.perform(get("/api/day53/teachers/"+id).header("Authorization",token)).andExpect(status().isOk());
            mvc.perform(get("/api/day53/teachers/"+other).header("Authorization",token)).andExpect(status().isForbidden());
            mvc.perform(get("/api/day53/teachers/candidates").header("Authorization",token))
                    .andExpect(jsonPath("$[*].id",contains(id)));
            mvc.perform(get("/api/day53/teachers/export").header("Authorization",token))
                    .andExpect(status().isOk()).andExpect(header().string("Content-Disposition",containsString("attachment")))
                    .andExpect(content().string(containsString(id+",")))
                    .andExpect(content().string(not(containsString(other+","))))
                    .andExpect(content().string(not(containsString("10003,"))));
        }
    }
    @Test void forgedFilterCannotLeakViaCandidatesOrExport() throws Exception {
        mvc.perform(get("/api/day53/teachers/candidates?teacherId=10002&role=admin").header("Authorization","Bearer day52-alice"))
                .andExpect(jsonPath("$",hasSize(0)));
        mvc.perform(get("/api/day53/teachers/export?teacherId=10002&role=admin").header("Authorization","Bearer day52-alice"))
                .andExpect(content().string("id,name,subject\r\n"));
    }
    @Test void adminScopeIsConsistentAndDoesNotPersistIntoNextRequest() throws Exception {
        String token="Bearer day52-admin";
        mvc.perform(get("/api/day53/teachers").header("Authorization",token)).andExpect(jsonPath("$.total").value(3));
        mvc.perform(get("/api/day53/teachers/candidates").header("Authorization",token)).andExpect(jsonPath("$",hasSize(3)));
        for(int id=10001;id<=10003;id++) {
            mvc.perform(get("/api/day53/teachers/"+id).header("Authorization",token)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/day53/teachers/export").header("Authorization",token))
                .andExpect(content().string(containsString("10001,")))
                .andExpect(content().string(containsString("10002,")))
                .andExpect(content().string(containsString("10003,")));
        mvc.perform(get("/api/day53/teachers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/day53/teachers").header("Authorization","Bearer day52-alice"))
                .andExpect(jsonPath("$.total").value(1));
    }
}
