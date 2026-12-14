package com.example.moviebooking;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import org.springframework.security.test.context.support.WithMockUser;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.profiles.active=test","spring.datasource.url=jdbc:h2:mem:tests;MODE=PostgreSQL"})
@AutoConfigureMockMvc
@WithMockUser(username="demo",roles="USER")
class BookingFlowTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;
    long show;
    String schedule;

    long create(String path, String body) throws Exception {
        String result = api.perform(post("/api/" + path).with(csrf()).with(user("demo").roles(path.equals("bookings")?"USER":"ADMIN")).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(result).get("id").asLong();
    }

    @BeforeEach
    void setup() throws Exception {
        long movie = create("movies", """
            {"title":"Orbit","language":"Telugu","durationMinutes":120}
            """);
        long theatre = create("theatres", """
            {"name":"Screen 1","city":"Hyderabad","capacity":4}
            """);
        schedule = """
            {"movieId":%d,"theatreId":%d,"startsAt":"%s","price":150.50}
            """.formatted(movie, theatre, Instant.now().plusSeconds(86400));
        show = create("shows", schedule);
    }

    String request(String seats) {
        return """
            {"showId":%d,"customer":"demo","seats":[%s]}
            """.formatted(show,seats);
    }

    @Test
    void cancellationRestoresSeats() throws Exception {
        long id = create("bookings", request("1,2"));
        api.perform(get("/api/bookings/" + id)).andExpect(jsonPath("$.total").value(301.0));
        api.perform(get("/api/shows/" + show + "/seats")).andExpect(content().json("[3,4]"));
        api.perform(patch("/api/bookings/" + id + "/cancel").with(csrf())).andExpect(jsonPath("$.cancelled").value(true));
        api.perform(get("/api/shows/" + show + "/seats")).andExpect(content().json("[1,2,3,4]"));
        create("bookings", request("2"));
    }

    @Test
    void simultaneousBookingsHaveOneWinner() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return api.perform(post("/api/bookings").with(user("demo")).with(csrf()).contentType("application/json")
                    .content(request("3"))).andReturn().getResponse().getStatus();
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(attempt);
            var second = pool.submit(attempt);
            var codes = new ArrayList<>(List.of(first.get(), second.get()));
            Collections.sort(codes);
            assertEquals(List.of(201,409), codes);
        }
    }

    @Test
    void invalidSeatsAreRejected() throws Exception {
        for (String seats : List.of("", "1,1", "0", "5", "null")) {
            api.perform(post("/api/bookings").with(user("demo")).with(csrf()).contentType("application/json").content(request(seats)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void overlappingShowsAreRejected() throws Exception {
        api.perform(post("/api/shows").with(csrf()).with(user("admin").roles("ADMIN")).contentType("application/json").content(schedule))
                .andExpect(status().isConflict());
    }

    @Test
    void privateTickets() throws Exception {
        long id = create("bookings",request("2"));
        api.perform(get("/api/bookings/"+id).with(user("other"))).andExpect(status().isNotFound());
        api.perform(patch("/api/bookings/"+id+"/cancel").with(user("other")).with(csrf()))
            .andExpect(status().isNotFound());
        api.perform(get("/api/bookings").with(user("other"))).andExpect(content().json("[]"));
    }

    @Test
    void rolesAndCsrf() throws Exception {
        api.perform(get("/api/bookings").with(anonymous())).andExpect(status().isUnauthorized());
        api.perform(post("/api/movies").with(csrf())).andExpect(status().isForbidden());
        api.perform(post("/api/bookings")).andExpect(status().isForbidden());
    }

    @Test
    void missingShowReturns404() throws Exception {
        api.perform(get("/api/shows/99999/seats")).andExpect(status().isNotFound());
    }
}
