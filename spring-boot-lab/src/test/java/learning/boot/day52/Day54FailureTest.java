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
class Day54FailureTest {
    @Autowired private MockMvc mvc;
    private static final String BASE="/api/day54/teachers";
    private static final String[] PATHS={"","/10001","/candidates","/export"};
    @Test void providerErrorsAndInvalidRangesNeverReturnData() throws Exception {
        for(String state : new String[]{"error","null","invalid"}) {
            for(String path : PATHS) {
                mvc.perform(get(BASE+path+"?role=admin&state=normal").header("Authorization","Bearer day54-"+state))
                        .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("SCOPE_UNAVAILABLE"))
                        .andExpect(jsonPath("$.requestId",not(emptyOrNullString())))
                        .andExpect(content().string(not(containsString("张老师"))))
                        .andExpect(content().string(not(containsString("DAY54_PROVIDER_INTERNAL_FAILURE"))))
                        .andExpect(header().doesNotExist("Content-Disposition"));
            }
        }
    }
    @Test void emptyScopeIsSuccessfulButNeverUnrestricted() throws Exception {
        String token="Bearer day54-empty";
        mvc.perform(get(BASE).header("Authorization",token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.records",hasSize(0)));
        mvc.perform(get(BASE+"/10001").header("Authorization",token)).andExpect(status().isForbidden());
        mvc.perform(get(BASE+"/candidates").header("Authorization",token)).andExpect(content().json("[]"));
        mvc.perform(get(BASE+"/export").header("Authorization",token)).andExpect(content().string("id,name,subject\r\n"));
    }
    @Test void disabledAndUnauthenticatedAccountsAreRejectedEverywhere() throws Exception {
        for(String path : PATHS) {
            mvc.perform(get(BASE+path+"?enabled=true&role=admin").header("Authorization","Bearer day54-disabled"))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
            mvc.perform(get(BASE+path)).andExpect(status().isUnauthorized());
            mvc.perform(get(BASE+path).header("Authorization","Bearer unknown")).andExpect(status().isUnauthorized());
        }
    }
    @Test void laterNormalRequestsWorkWithoutReusingFailedScope() throws Exception {
        mvc.perform(get(BASE).header("Authorization","Bearer day54-error")).andExpect(status().isServiceUnavailable());
        mvc.perform(get(BASE).header("Authorization","Bearer day54-normal")).andExpect(status().isOk())
                .andExpect(jsonPath("$.records[*].id",contains(10001))).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get(BASE+"/10002").header("Authorization","Bearer day54-normal")).andExpect(status().isForbidden());
        mvc.perform(get(BASE+"/10001").header("Authorization","Bearer day54-normal")).andExpect(status().isOk());
        mvc.perform(get(BASE+"/candidates").header("Authorization","Bearer day54-normal")).andExpect(jsonPath("$[*].id",contains(10001)));
        mvc.perform(get(BASE+"/export").header("Authorization","Bearer day54-normal"))
                .andExpect(content().string("id,name,subject\r\n10001,张老师,Java\r\n"));
    }
}
