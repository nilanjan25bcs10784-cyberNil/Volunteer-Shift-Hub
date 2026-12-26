package edu.sst.volunteershifthub;

import static org.assertj.core.api.Assertions.assertThat;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

class RestartPersistenceTests {

    @TempDir
    Path directory;

    @Test
    void recordsSurviveARestart() {
        OrganizerProfileResponse profile;
        VolunteerShiftResponse shift;
        try (ConfigurableApplicationContext app = start()) {
            profile = app.getBean(OrganizerProfileService.class).create(new OrganizerProfileCreateRequest(
                    "River Cleanup Collective", "river-team@example.test", "Organizes riverside cleanups",
                    List.of("environment")));
            shift = app.getBean(VolunteerShiftService.class).create(new VolunteerShiftCreateRequest(
                    "Riverside sorting shift", "Saturday 09:00 at the east entrance", List.of("cleanup"),
                    profile.id()));
        }
        try (ConfigurableApplicationContext app = start()) {
            assertThat(app.getBean(OrganizerProfileService.class).findAll(0, 10).content())
                    .containsExactly(profile);
            assertThat(app.getBean(VolunteerShiftService.class).findByOwnerId(profile.id(), 0, 10).content())
                    .containsExactly(shift);
        }
    }

    private ConfigurableApplicationContext start() {
        return SpringApplication.run(VolunteerShiftHubApplication.class,
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("db").toAbsolutePath());
    }
}
