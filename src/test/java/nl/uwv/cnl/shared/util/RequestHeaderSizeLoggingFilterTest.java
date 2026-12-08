package nl.uwv.cnl.shared.util;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RequestHeaderSizeLoggingFilterTest {

    @Test
    void logsApproximateTotalHeaderSizeAndContinuesFilterChain() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(RequestHeaderSizeLoggingFilter.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            RequestHeaderSizeLoggingFilter filter = new RequestHeaderSizeLoggingFilter();
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items");
            request.addHeader("X-Test", "abc");      // 6 + 3 + 4 = 13
            request.addHeader("Accept", "text/xml"); // 6 + 8 + 4 = 18 -> total 31
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            assertThat(chain.getRequest()).isSameAs(request);
            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anyMatch(msg -> msg.contains("Request [GET /api/items] - Total Header Size: 31 bytes"));
        } finally {
            logger.detachAppender(appender);
        }
    }
}
