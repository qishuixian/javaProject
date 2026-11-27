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
class Day55CountTest {
    @Autowired private MockMvc mvc;
    private static final String BASE="/api/day55/teachers";
    @Test void adminHasThreeAuthorizedButOnlyTwoOnFirstPage() throws Exception {
        mvc.perform(get(BASE).header("Authorization","Bearer day52-admin"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.databaseTotal").value(3))
                .andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.currentCount").value(2))
                .andExpect(jsonPath("$.records[*].id",contains(10001,10002)));
    }
    @Test void filtersChangeTotalButNotAuthorizedCount() throws Exception {
        mvc.perform(get(BASE).param("subject","Java").header("Authorization","Bearer day52-admin"))
                .andExpect(jsonPath("$.databaseTotal").value(3)).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[*].id",contains(10001)));
        mvc.perform(get(BASE).param("subject","Java").param("teacherId","10002").header("Authorization","Bearer day52-admin"))
                .andExpect(jsonPath("$.databaseTotal").value(3)).andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.records",hasSize(0)));
    }
    @Test void teacherCountsNeverRevealUnrestrictedTotal() throws Exception {
        mvc.perform(get(BASE+"?role=admin&teacherId=10002").header("Authorization","Bearer day52-alice").header("X-Role","admin"))
                .andExpect(jsonPath("$.databaseTotal").value(1)).andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.currentCount").value(0));
        mvc.perform(get(BASE).header("Authorization","Bearer day52-bob"))
                .andExpect(jsonPath("$.databaseTotal").value(1)).andExpect(jsonPath("$.records[*].id",contains(10002)));
    }
    @Test void emptyPageDoesNotResetEitherTotal() throws Exception {
        for(String page:new String[]{"3","2147483647"}) {
            mvc.perform(get(BASE).param("page",page).header("Authorization","Bearer day52-admin"))
                    .andExpect(jsonPath("$.databaseTotal").value(3)).andExpect(jsonPath("$.total").value(3))
                    .andExpect(jsonPath("$.currentCount").value(0));
        }
        mvc.perform(get(BASE+"?page=2").header("Authorization","Bearer day52-admin"))
                .andExpect(jsonPath("$.records[*].id",contains(10003))).andExpect(jsonPath("$.total").value(3));
    }
    @Test void invalidPagesAndCredentialsAreRejected() throws Exception {
        for(String query:new String[]{"page=0","page=-1","pageSize=0","pageSize=101","page=abc"}) {
            mvc.perform(get(BASE+"?"+query).header("Authorization","Bearer day52-admin")).andExpect(status().isBadRequest());
        }
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).header("Authorization","Bearer unknown")).andExpect(status().isUnauthorized());
    }
}
