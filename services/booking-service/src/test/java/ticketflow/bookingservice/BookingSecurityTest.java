package ticketflow.bookingservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.dto.EventResponse;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "eureka.client.enabled=false",
    "spring.cloud.discovery.enabled=false"
})
class BookingSecurityTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private EventClient eventClient;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private MockMvc mvc;

    private final String body =
        "{\"eventId\":1,\"quantity\":2}";

    @BeforeEach
    void setup() {

        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        when(eventClient.getById(1L))
                .thenReturn(mock(EventResponse.class));
    }

    @Test
    void bookingWithoutToken() throws Exception {

        mvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nadaCanCreateBooking() throws Exception {

        createBooking();
    }

    @Test
    void souadCannotCancelNadaBooking() throws Exception {

        long id = createBooking();

        mvc.perform(delete("/api/bookings/" + id)
                .with(jwt()
                    .jwt(j -> j.subject("souad"))
                    .authorities(new SimpleGrantedAuthority(
                            "ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void nadaCanCancelHerBooking() throws Exception {

        long id = createBooking();

        mvc.perform(delete("/api/bookings/" + id)
                .with(jwt()
                    .jwt(j -> j.subject("nada"))
                    .authorities(new SimpleGrantedAuthority(
                            "ROLE_CUSTOMER"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void douniaCanSeeAllBookings() throws Exception {

        mvc.perform(get("/api/bookings")
                .with(jwt()
                    .jwt(j -> j.subject("dounia"))
                    .authorities(new SimpleGrantedAuthority(
                            "ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    private long createBooking() throws Exception {

        String response = mvc.perform(post("/api/bookings")
                .with(jwt()
                    .jwt(j -> j.subject("nada"))
                    .authorities(new SimpleGrantedAuthority(
                            "ROLE_CUSTOMER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value("nada"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = JsonPath.read(response, "$.id");

        return id.longValue();
    }
}