package ticketflow.bookingservice.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class FeignRequestInterceptor {

    @Bean
    public RequestInterceptor requestInterceptor() {

        return template -> {

            if (RequestContextHolder.getRequestAttributes()
                    instanceof ServletRequestAttributes attributes) {

                String token = attributes.getRequest()
                        .getHeader(HttpHeaders.AUTHORIZATION);

                if (token != null && token.startsWith("Bearer ")) {
                    template.header(
                        HttpHeaders.AUTHORIZATION, token);
                }
            }
        };
    }
}