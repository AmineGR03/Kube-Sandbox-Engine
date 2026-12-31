package dev.kubesandbox.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Runs against a real PostgreSQL: the double-booking rule lives in its unique constraint. */
@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    /**
     * Starts PostgreSQL in Docker by default. The pipeline has no Docker: it sets
     * TEST_DATABASE=external and provides a database through DB_URL.
     */
    @TestConfiguration
    static class Database {

        @Bean
        @ServiceConnection
        @ConditionalOnProperty(name = "test.database", havingValue = "container", matchIfMissing = true)
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    BookingService service;
    @Autowired
    TimeSlotRepository slots;
    @Autowired
    AppointmentRepository appointments;

    Long slotId;

    @BeforeEach
    void oneFreeSlot() {
        appointments.deleteAll();
        slots.deleteAll();
        slotId = slots.save(new TimeSlot("Dr. Test", "Testing", LocalDateTime.now().plusDays(1))).getId();
    }

    @Test
    void bookedSlotIsShownAsTakenWithoutThePatientName() throws Exception {
        service.book(new BookingRequest(slotId, "Nadia", null));

        mvc.perform(get("/api/slots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].booked").value(true))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Nadia"))));
    }

    @Test
    void secondBookingOfTheSameSlotIsRejected() throws Exception {
        mvc.perform(bookSlot("Nadia")).andExpect(status().isCreated());
        mvc.perform(bookSlot("Hugo")).andExpect(status().isConflict());
    }

    @Test
    void onlyOneOfManySimultaneousBookingsWins() throws Exception {
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String patient = "Patient " + i;
            attempts.add(() -> {
                try {
                    service.book(new BookingRequest(slotId, patient, null));
                    return true;
                } catch (BookingException e) {
                    return false;
                }
            });
        }

        int won = 0;
        try (var pool = Executors.newFixedThreadPool(20)) {
            for (Future<Boolean> result : pool.invokeAll(attempts)) {
                won += result.get() ? 1 : 0;
            }
        }

        assertThat(won).isEqualTo(1);
        assertThat(appointments.count()).isEqualTo(1);
    }

    @Test
    void cancellingFreesTheSlot() throws Exception {
        UUID reference = service.book(new BookingRequest(slotId, "Nadia", null));

        mvc.perform(delete("/api/appointments/" + reference)).andExpect(status().isNoContent());

        mvc.perform(bookSlot("Hugo")).andExpect(status().isCreated());
    }

    @Test
    void invalidRequestsAreRefused() throws Exception {
        mvc.perform(bookSlot(" ")).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/appointments/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void pageRendersAndReadinessIsUp() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Dr. Test")));
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder bookSlot(String patient) {
        return post("/api/appointments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"slotId\": %d, \"patientName\": \"%s\"}".formatted(slotId, patient));
    }
}
