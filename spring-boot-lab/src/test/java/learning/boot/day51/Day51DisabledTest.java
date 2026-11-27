package learning.boot.day51;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Day51DisabledTest {
    @Autowired private MockMvc mvc;
    @Test void fixtureEndpointsDoNotExistOutsideLocal() throws Exception {
        mvc.perform(get("/api/day51/me").header("Authorization", "Bearer day51-alice"))
                .andExpect(status().isNotFound());
        for (String day : new String[]{"day52", "day53", "day54", "day55"}) {
            for (String suffix : new String[]{"", "/10001", "/candidates", "/export"}) {
                mvc.perform(get("/api/"+day+"/teachers"+suffix).header("Authorization", "Bearer day52-admin"))
                        .andExpect(status().isNotFound());
            }
        }
    }
}
