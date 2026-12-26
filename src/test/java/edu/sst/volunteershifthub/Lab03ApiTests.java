package edu.sst.volunteershifthub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:lab03-tests")
@AutoConfigureMockMvc
class Lab03ApiTests {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private OrganizerProfileService profileService;
    @Autowired
    private VolunteerShiftService shiftService;
    @Autowired
    private OrganizerProfileRepository profiles;
    @Autowired
    private VolunteerShiftRepository shifts;

    private OrganizerProfileResponse owner;
    private VolunteerShiftResponse shift;

    @BeforeEach
    void createRecords() {
        shifts.deleteAll();
        profiles.deleteAll();
        owner = profileService.create(new OrganizerProfileCreateRequest(
                "River Cleanup Collective", "river-team@example.test", "Organizes riverside cleanups",
                List.of("environment", "cleanup")));
        shift = createShift("Riverside sorting shift");
    }

    // Validation

    @ParameterizedTest
    @CsvSource({"1,400", "2,201", "100,201", "101,400"})
    void nameLengthLimits(int length, int expected) throws Exception {
        send(post("/api/profiles"), profile("  " + "n".repeat(length) + "  ", "a@example.test", "Valid text", "[]"))
                .andExpect(status().is(expected));
    }

    @ParameterizedTest
    @CsvSource({"4,400", "5,201", "1000,201", "1001,400"})
    void descriptionLengthLimits(int length, int expected) throws Exception {
        send(post("/api/listings"), listing("Valid title", "  " + "d".repeat(length) + "  ", "[]", owner.id()))
                .andExpect(status().is(expected));
    }

    @ParameterizedTest
    @CsvSource({"0,1,201", "10,40,201", "11,1,400", "1,41,400"})
    void tagLimits(int count, int length, int expected) throws Exception {
        List<String> tags = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            tags.add("\" " + (char) ('a' + i) + "t".repeat(length - 1) + " \"");
        }
        send(post("/api/profiles"), profile("Valid name", "a@example.test", "Valid text", tags.toString()))
                .andExpect(status().is(expected));
        send(post("/api/listings"), listing("Valid title", "Valid text", tags.toString(), owner.id()))
                .andExpect(status().is(expected));
    }

    @Test
    void textIsStoredTrimmed() throws Exception {
        send(patch("/api/profiles/{id}", owner.id()), "{\"name\":\"  New name  \",\"tags\":[\" Parks \"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.tags", contains("parks")));
    }

    @Test
    void invalidBodiesListEachField() throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(post("/api/profiles"),
                put("/api/profiles/{id}", owner.id()))) {
            expectError(send(request, "{\"name\":\" \",\"email\":\"bad\",\"tags\":[\"ok\",\" \"]}"), 400)
                    .andExpect(jsonPath("$.errors", aMapWithSize(4)))
                    .andExpect(jsonPath("$.errors", hasKey("name")))
                    .andExpect(jsonPath("$.errors", hasKey("email")))
                    .andExpect(jsonPath("$.errors", hasKey("description")))
                    .andExpect(jsonPath("$.errors", hasKey("tags[1]")));
        }
        for (MockHttpServletRequestBuilder request : List.of(post("/api/listings"),
                put("/api/listings/{id}", shift.id()))) {
            expectError(send(request, "{\"title\":\"x\",\"description\":\"d\",\"ownerId\":0}"), 400)
                    .andExpect(jsonPath("$.errors", aMapWithSize(4)))
                    .andExpect(jsonPath("$.errors", hasKey("title")))
                    .andExpect(jsonPath("$.errors", hasKey("description")))
                    .andExpect(jsonPath("$.errors", hasKey("tags")))
                    .andExpect(jsonPath("$.errors", hasKey("ownerId")));
        }
        assertNothingChanged();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "name|null", "name|\" \"", "name|\"x\"", "email|null", "email|\"\"", "email|\"bad\"",
            "description|null", "description|\"abcd\"", "tags|null", "tags|\"text\""})
    void invalidProfilePatchesNameTheField(String field, String value) throws Exception {
        expectError(send(patch("/api/profiles/{id}", owner.id()),
                "{\"description\":\"Valid text\",\"%s\":%s}".formatted(field, value)), 400)
                .andExpect(jsonPath("$.errors", aMapWithSize(1)))
                .andExpect(jsonPath("$.errors", hasKey(field)));
        assertNothingChanged();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "title|null", "title|\"x\"", "description|null", "description|\"abcd\"", "tags|null",
            "ownerId|null", "ownerId|0", "ownerId|-1", "ownerId|1.5", "ownerId|\"abc\"", "ownerId|\"\""})
    void invalidListingPatchesNameTheField(String field, String value) throws Exception {
        expectError(send(patch("/api/listings/{id}", shift.id()), "{\"%s\":%s}".formatted(field, value)), 400)
                .andExpect(jsonPath("$.errors", aMapWithSize(1)))
                .andExpect(jsonPath("$.errors", hasKey(field)));
        assertNothingChanged();
    }

    @Test
    void emptyPatchChangesNothingAndEmptyArrayClearsTags() throws Exception {
        send(patch("/api/profiles/{id}", owner.id()), "{}").andExpect(status().isOk());
        send(patch("/api/listings/{id}", shift.id()), "{}").andExpect(status().isOk());
        assertNothingChanged();

        send(patch("/api/profiles/{id}", owner.id()), "{\"tags\":[]}").andExpect(status().isOk());
        send(patch("/api/listings/{id}", shift.id()), "{\"tags\":[]}").andExpect(status().isOk());
        assertThat(profileService.findById(owner.id()).tags()).isEmpty();
        assertThat(profileService.findById(owner.id()).name()).isEqualTo(owner.name());
        assertThat(shiftService.findById(shift.id()).tags()).isEmpty();
        assertThat(shiftService.findById(shift.id()).title()).isEqualTo(shift.title());
    }

    @ParameterizedTest
    @CsvSource({
            "/api/profiles/0,id", "/api/profiles/-1,id", "/api/profiles/abc,id",
            "/api/listings/0,id", "/api/listings/-1,id", "/api/listings/abc,id",
            "/api/listings/by-owner/0,ownerId", "/api/listings/by-owner/abc,ownerId",
            "/api/profiles/search,tag", "/api/profiles/search?tag=,tag", "/api/profiles/search?tag=%20%20,tag",
            "/api/listings/search,tag", "/api/listings/search?tag=,tag", "/api/listings/search?tag=%20%20,tag"})
    void invalidParametersNameTheParameter(String path, String parameter) throws Exception {
        expectError(mvc.perform(get(java.net.URI.create(path))), 400)
                .andExpect(jsonPath("$.errors", hasKey(parameter)));
    }

    @Test
    void searchTagLengthIsCheckedAfterTrimming() throws Exception {
        for (String route : List.of("/api/profiles/search", "/api/listings/search")) {
            mvc.perform(get(route).param("tag", "  " + "t".repeat(40) + "  ")).andExpect(status().isOk());
            mvc.perform(get(route).param("tag", "t".repeat(41))).andExpect(status().isBadRequest());
            mvc.perform(get(route).param("tag", " CLEANUP ")).andExpect(jsonPath("$.totalElements").value(1));
        }
    }

    // Paging

    @Test
    void allCollectionRoutesPageInIdOrder() throws Exception {
        for (int i = 2; i <= 5; i++) {
            profileService.create(new OrganizerProfileCreateRequest(
                    "Organizer " + i, "o" + i + "@example.test", "Valid text", List.of("cleanup", "tag" + i)));
            createShift("Shift " + i);
        }
        List<Integer> profileIds = profiles.findAll().stream().map(p -> p.getId().intValue()).sorted().toList();
        List<Integer> shiftIds = shifts.findAll().stream().map(s -> s.getId().intValue()).sorted().toList();

        for (String route : collectionRoutes()) {
            List<Integer> ids = route.startsWith("/api/profiles") ? profileIds : shiftIds;
            expectPage(route, 0, 2, ids.subList(0, 2), 5, 3, true, false);
            expectPage(route, 1, 2, ids.subList(2, 4), 5, 3, false, false);
            expectPage(route, 2, 2, ids.subList(4, 5), 5, 3, false, true);
            expectPage(route, 3, 2, List.of(), 5, 3, false, true);
            expectPage(route, Integer.MAX_VALUE, 100, List.of(), 5, 1, false, true);
            mvc.perform(get(route)).andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(10));
        }
    }

    @Test
    void noMatchesIsBothFirstAndLast() throws Exception {
        for (String route : List.of("/api/profiles/search?tag=none", "/api/listings/search?tag=none")) {
            expectPage(route, 0, 10, List.of(), 0, 0, true, true);
            expectPage(route, 4, 10, List.of(), 0, 0, true, true);
        }
    }

    @Test
    void invalidPagingIsRejectedOnEveryCollectionRoute() throws Exception {
        for (String route : collectionRoutes()) {
            for (String[] bad : new String[][] {{"page", "-1"}, {"page", "abc"}, {"size", "0"}, {"size", "101"},
                    {"size", "1.5"}}) {
                expectError(mvc.perform(get(route).param(bad[0], bad[1])), 400)
                        .andExpect(jsonPath("$.errors", aMapWithSize(1)))
                        .andExpect(jsonPath("$.errors", hasKey(bad[0])));
            }
        }
    }

    // Errors

    @Test
    void notFoundAndConflictUseTheErrorFormat() throws Exception {
        for (String path : List.of("/api/profiles/999999", "/api/listings/999999", "/api/listings/by-owner/999999",
                "/api/unknown")) {
            expectError(mvc.perform(get(path)), 404)
                    .andExpect(jsonPath("$.path").value(path))
                    .andExpect(jsonPath("$.errors", aMapWithSize(0)));
        }
        expectError(send(post("/api/profiles"),
                profile("Copy", "RIVER-team@example.test", "Valid text", "[]")), 409)
                .andExpect(jsonPath("$.message", containsString("river-team@example.test")))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));
        assertThat(profiles.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "[]", "not json"})
    void malformedBodiesAreRejected(String body) throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(post("/api/profiles"), post("/api/listings"),
                put("/api/profiles/{id}", owner.id()), patch("/api/listings/{id}", shift.id()))) {
            expectError(send(request, body), 400).andExpect(jsonPath("$.errors", aMapWithSize(0)));
        }
        assertNothingChanged();
    }

    @Test
    void frameworkErrorsKeepTheirStatus() throws Exception {
        expectError(mvc.perform(delete("/api/profiles")), 405).andExpect(header().exists("Allow"));
        expectError(mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("x")), 415);
        expectError(mvc.perform(get("/api/profiles").accept(MediaType.APPLICATION_XML)), 406);
    }

    @Test
    void servicesRejectInvalidValuesThemselves() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> profileService.findAll(-1, 10))
                .isInstanceOf(InvalidRequestException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> shiftService.searchByTag(" ", 0, 10))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void simultaneousDuplicateEmailsCreateOneProfile() throws Exception {
        int callers = 8;
        CountDownLatch start = new CountDownLatch(1);
        int created = 0;
        try (var pool = Executors.newFixedThreadPool(callers)) {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < callers; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return profileService.create(new OrganizerProfileCreateRequest(
                            "Same email", "same@example.test", "Valid text", List.of("tag")));
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                try {
                    result.get();
                    created++;
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(DuplicateOrganizerProfileEmailException.class);
                }
            }
        }
        assertThat(created).isEqualTo(1);
        assertThat(profiles.count()).isEqualTo(2);
    }

    private List<String> collectionRoutes() {
        return List.of("/api/profiles", "/api/profiles/search?tag=cleanup", "/api/listings",
                "/api/listings/search?tag=cleanup", "/api/listings/by-owner/" + owner.id());
    }

    private void expectPage(String route, int page, int size, List<Integer> ids, int totalElements, int totalPages,
                            boolean first, boolean last) throws Exception {
        String json = mvc.perform(get(route).param("page", "" + page).param("size", "" + size))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(7)))
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.totalPages").value(totalPages))
                .andExpect(jsonPath("$.first").value(first))
                .andExpect(jsonPath("$.last").value(last))
                .andReturn().getResponse().getContentAsString();
        List<Integer> actual = com.jayway.jsonpath.JsonPath.read(json, "$.content[*].id");
        assertThat(actual).isEqualTo(ids);
    }

    private static ResultActions expectError(ResultActions result, int expected) throws Exception {
        return result.andExpect(status().is(expected))
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.status").value(expected))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").isNotEmpty())
                .andExpect(jsonPath("$.errors").isMap());
    }

    private void assertNothingChanged() {
        assertThat(profileService.findAll(0, 10).content()).containsExactly(owner);
        assertThat(shiftService.findAll(0, 10).content()).containsExactly(shift);
    }

    private VolunteerShiftResponse createShift(String title) {
        return shiftService.create(new VolunteerShiftCreateRequest(
                title, "Saturday 09:00 at the east entrance", List.of("cleanup"), owner.id()));
    }

    private static String profile(String name, String email, String description, String tags) {
        return "{\"name\":\"%s\",\"email\":\"%s\",\"description\":\"%s\",\"tags\":%s}"
                .formatted(name, email, description, tags);
    }

    private static String listing(String title, String description, String tags, long ownerId) {
        return "{\"title\":\"%s\",\"description\":\"%s\",\"tags\":%s,\"ownerId\":%d}"
                .formatted(title, description, tags, ownerId);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
