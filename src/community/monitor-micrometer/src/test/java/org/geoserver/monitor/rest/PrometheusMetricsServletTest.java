/* (c) 2025 Open Source Geospatial Foundation - all rights reserved
 * This code is licensed under the GPL 2.0 license, available at the root
 * application directory.
 *
 * Micrometer is licensed under the Apache License, Version 2.0.
 * See https://github.com/micrometer-metrics/micrometer/blob/main/LICENSE for details.
 */

package org.geoserver.monitor.rest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import jakarta.servlet.ServletContext;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletConfig;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.GenericWebApplicationContext;

/**
 * Tests {@link PrometheusMetricsServlet} directly, as a plain servlet, rather than through Spring MVC dispatch: the
 * whole point of this servlet is to bypass Spring's content negotiation, which
 * {@link org.geoserver.test.GeoServerSystemTestSupport}'s mock dispatch mechanism cannot exercise.
 */
public class PrometheusMetricsServletTest {

    private PrometheusMeterRegistry meterRegistry;
    private PrometheusMetricsServlet servlet;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @Before
    public void setup() throws Exception {
        meterRegistry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        GenericWebApplicationContext context = new GenericWebApplicationContext();
        context.getBeanFactory().registerSingleton("prometheusMeterRegistry", meterRegistry);
        context.refresh();

        ServletContext servletContext = new MockServletContext();
        servletContext.setAttribute(WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE, context);

        servlet = new PrometheusMetricsServlet();
        servlet.init(new MockServletConfig(servletContext));

        request = new MockHttpServletRequest(servletContext);
        request.setMethod("GET");
        response = new MockHttpServletResponse();
    }

    @Test
    public void testMetricsEndpointIgnoresAcceptHeader() throws Exception {
        // This is exactly the kind of "Accept" header GeoServer's REST content negotiation
        // rejects with 406 for Spring MVC endpoints (e.g. the OpenTelemetry Collector's
        // Prometheus receiver sends this); the raw servlet must ignore it entirely.
        request.addHeader(
                "Accept",
                "application/openmetrics-text;version=1.0.0,application/openmetrics-text;version=0.0.1;q=0.75,"
                        + "text/plain;version=0.0.4;q=0.5,*/*;q=0.1");

        servlet.service(request, response);

        assertEquals(200, response.getStatus());
        assertTrue(response.getContentType().startsWith("text/plain"));
        assertTrue(response.getContentType().contains("UTF-8"));
    }

    @Test
    public void testMetricsEndpointContent() throws Exception {
        Timer timerMetric = meterRegistry.timer("timer", "tagA", "A", "tagB", "B", "tagC", "C");
        timerMetric.record(5, TimeUnit.SECONDS);
        timerMetric.record(10, TimeUnit.SECONDS);

        Counter counterMetric = meterRegistry.counter("counter", "tagA", "A", "tagB", "B");
        counterMetric.increment(3.0);

        servlet.service(request, response);

        assertEquals(200, response.getStatus());

        List<String> metricPageLines =
                Arrays.asList(response.getContentAsString().split("\n"));

        assertTrue(metricPageLines.containsAll(List.of(
                "timer_seconds_count{tagA=\"A\",tagB=\"B\",tagC=\"C\"} 2",
                "timer_seconds_sum{tagA=\"A\",tagB=\"B\",tagC=\"C\"} 15.0",
                "timer_seconds_max{tagA=\"A\",tagB=\"B\",tagC=\"C\"} 10.0",
                "counter_total{tagA=\"A\",tagB=\"B\"} 3.0")));
    }
}
