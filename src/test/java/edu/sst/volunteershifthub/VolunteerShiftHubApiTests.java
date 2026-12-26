package edu.sst.volunteershifthub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api-tests")
@AutoConfigureMockMvc
class VolunteerShiftHubApiTests {

    private static final String PROFILE = """
            {"name":"River Cleanup Collective","email":"river-team@example.test",
             "description":"Organizes riverside cleanups","tags":["environment"]}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private OrganizerProfileRepository profiles;
    @Autowired
    private VolunteerShiftRepository shifts;

    @BeforeEach
    void clearDatabase() {
        shifts.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void sampleWalkthrough() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);

        mvc.perform(get("/api/profiles/search").param("tag", "environment"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[*].id", contains((int) owner)));
        mvc.perform(get("/api/listings/search").param("tag", "cleanup"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[*].id", contains((int) shift)));
        mvc.perform(get("/api/listings/by-owner/{id}", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Riverside sorting shift"))
                .andExpect(jsonPath("$.content[0].ownerId").value(owner));
    }

    @Test
    void readsReturnExactlyTheDtoFields() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);

        mvc.perform(get("/api/profiles/{id}", owner)).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":%d,"name":"River Cleanup Collective","email":"river-team@example.test",
                         "description":"Organizes riverside cleanups","tags":["environment"]}""".formatted(owner),
                        org.springframework.test.json.JsonCompareMode.STRICT));
        mvc.perform(get("/api/listings/{id}", shift)).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":%d,"title":"Riverside sorting shift",
                         "description":"Saturday 09:00 at the east entrance","tags":["cleanup"],
                         "ownerId":%d}""".formatted(shift, owner),
                        org.springframework.test.json.JsonCompareMode.STRICT));
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void emptyResultsAreEmptyPages() throws Exception {
        long owner = createProfile(PROFILE);
        for (String path : new String[] {"/api/listings", "/api/listings/by-owner/" + owner,
                "/api/listings/search?tag=none", "/api/profiles/search?tag=none"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().json("""
                    {"content":[],"page":0,"size":10,"totalElements":0,"totalPages":0,"first":true,"last":true}""",
                    org.springframework.test.json.JsonCompareMode.STRICT));
        }
    }

    @Test
    void replaceUpdatesEveryFieldAndKeepsTheId() throws Exception {
        long owner = createProfile(PROFILE);
        long other = createProfile(profile("Food Bank", "food@example.test"));
        long shift = createShift(owner);

        send(put("/api/profiles/{id}", owner), """
                {"name":"New name","email":"new@example.test","description":"New mission","tags":["parks"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(owner))
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.description").value("New mission"))
                .andExpect(jsonPath("$.tags", contains("parks")));
        send(put("/api/listings/{id}", shift), """
                {"title":"New title","description":"New details","tags":["food"],"ownerId":%d}""".formatted(other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shift))
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.tags", contains("food")))
                .andExpect(jsonPath("$.ownerId").value(other));
        // The old tag is gone from the database, not only from the response.
        mvc.perform(get("/api/listings/search").param("tag", "cleanup")).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void replaceNeedsEveryField() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);
        send(put("/api/profiles/{id}", owner), "{\"name\":\"Only a name\"}").andExpect(status().isBadRequest());
        send(put("/api/listings/{id}", shift), "{\"title\":\"Only a title\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFields() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);

        send(patch("/api/profiles/{id}", owner), "{\"description\":\"Updated\"}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/profiles/{id}", owner))
                .andExpect(jsonPath("$.description").value("Updated"))
                .andExpect(jsonPath("$.name").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.tags", contains("environment")));

        send(patch("/api/listings/{id}", shift), "{\"title\":\"Updated\"}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/listings/{id}", shift))
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.tags", contains("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(owner));
    }

    @Test
    void tagSearchIgnoresCaseMatchesWholeTagsAndReturnsEachRecordOnce() throws Exception {
        createProfile("""
                {"name":"Parks","email":"a@example.test","description":"Parks group","tags":["Environment","ENVIRONMENT","parks"]}""");
        mvc.perform(get("/api/profiles/search").param("tag", "eNvIrOnMeNt"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].tags", contains("environment", "parks")));
        mvc.perform(get("/api/profiles/search").param("tag", "environ")).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/profiles/search").param("tag", "%")).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void duplicateEmailIsAConflictInAnyCase() throws Exception {
        long first = createProfile(PROFILE);
        long second = createProfile(profile("Food Bank", "food@example.test"));

        send(post("/api/profiles"), profile("Copy", "RIVER-team@Example.test")).andExpect(status().isConflict());
        send(put("/api/profiles/{id}", second), profile("Food Bank", "River-Team@example.test"))
                .andExpect(status().isConflict());
        send(patch("/api/profiles/{id}", second), "{\"email\":\"river-team@example.test\"}")
                .andExpect(status().isConflict());
        // Keeping its own email is not a conflict.
        send(put("/api/profiles/{id}", first), PROFILE).andExpect(status().isOk());
        assertThat(profiles.count()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            "{\"name\":\" \",\"email\":\"a@example.test\",\"description\":\"Valid text\",\"tags\":[\"t\"]}",
            "{\"name\":\"Valid name\",\"email\":\"not-an-email\",\"description\":\"Valid text\",\"tags\":[\"t\"]}",
            "{\"name\":\"Valid name\",\"email\":\"a@example.test\",\"description\":\"Valid text\",\"tags\":[\" \"]}"})
    void invalidProfilesAreRejected(String body) throws Exception {
        send(post("/api/profiles"), body).andExpect(status().isBadRequest());
        assertThat(profiles.count()).isZero();
    }

    @Test
    void otherInvalidInputIsRejected() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);
        send(post("/api/listings"), "{\"title\":\"Valid title\",\"description\":\"Valid text\",\"tags\":[\"t\"]}")
                .andExpect(status().isBadRequest());
        send(patch("/api/profiles/{id}", owner), "{\"name\":\" \"}").andExpect(status().isBadRequest());
        send(patch("/api/listings/{id}", shift), "{\"tags\":null}").andExpect(status().isBadRequest());
        for (String path : new String[] {"/api/profiles/abc", "/api/listings/abc", "/api/profiles/search",
                "/api/listings/search", "/api/profiles/search?tag=", "/api/listings/search?tag="}) {
            mvc.perform(get(path)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void missingRecordsAndOwnersAreNotFound() throws Exception {
        long owner = createProfile(PROFILE);
        long shift = createShift(owner);
        String unknownOwner = "{\"title\":\"Valid title\",\"description\":\"Valid text\",\"tags\":[\"t\"],\"ownerId\":999999}";

        for (String path : new String[] {"/api/profiles/999999", "/api/listings/999999",
                "/api/listings/by-owner/999999"}) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
        send(put("/api/profiles/999999"), PROFILE).andExpect(status().isNotFound());
        send(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        send(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
        send(post("/api/listings"), unknownOwner).andExpect(status().isNotFound());
        send(put("/api/listings/{id}", shift), unknownOwner).andExpect(status().isNotFound());
        send(patch("/api/listings/{id}", shift), "{\"ownerId\":999999}").andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/{id}", shift)).andExpect(jsonPath("$.ownerId").value(owner));
    }

    private long createProfile(String body) throws Exception {
        return idOf(send(post("/api/profiles"), body).andExpect(status().isCreated()));
    }

    private long createShift(long ownerId) throws Exception {
        return idOf(send(post("/api/listings"), """
                {"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance",
                 "tags":["cleanup"],"ownerId":%d}""".formatted(ownerId)).andExpect(status().isCreated()));
    }

    private static String profile(String name, String email) {
        return "{\"name\":\"%s\",\"email\":\"%s\",\"description\":\"Valid text\",\"tags\":[\"t\"]}".formatted(name, email);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long idOf(ResultActions result) throws Exception {
        Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
