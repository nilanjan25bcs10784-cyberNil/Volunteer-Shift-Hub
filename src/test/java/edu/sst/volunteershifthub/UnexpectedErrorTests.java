package edu.sst.volunteershifthub;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.volunteershifthub.controller.OrganizerProfileController;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

/** Simulates a failure inside the service to exercise catchAll. */
@WebMvcTest(OrganizerProfileController.class)
class UnexpectedErrorTests {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private OrganizerProfileService service;

    @Test
    void unexpectedErrorsReturnASafeResponse() throws Exception {
        when(service.findAll(anyInt(), anyInt())).thenThrow(new IllegalStateException("secret database detail"));

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("""
                        {"status":500,"message":"Internal server error","path":"/api/profiles","errors":{}}""",
                        JsonCompareMode.STRICT));
    }
}
