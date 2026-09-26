package nl.uwv.cnl.shared.util;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Slf4j
@Component
@ConditionalOnProperty(name = "cnl.log.request.enabled", havingValue = "true")
public class RequestHeaderSizeLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        long totalHeaderSizeBytes = 0;

        // Iterate through all header names
        for (String headerName : Collections.list(request.getHeaderNames())) {
            // Retrieve all values for the given header name
            for (String headerValue : Collections.list(request.getHeaders(headerName))) {
                if (headerValue != null) {
                    // Approximate size: "Header-Name: Value\r\n"
                    totalHeaderSizeBytes += headerName.length() + headerValue.length() + 4;
                }
            }
        }

        log.info("Request [{} {}] - Total Header Size: {} bytes", request.getMethod(), request.getRequestURI(), totalHeaderSizeBytes);

        filterChain.doFilter(request, response);
    }
}
