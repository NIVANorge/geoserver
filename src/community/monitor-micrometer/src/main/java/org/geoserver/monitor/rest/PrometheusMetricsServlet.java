/* (c) 2025 Open Source Geospatial Foundation - all rights reserved
 * This code is licensed under the GPL 2.0 license, available at the root
 * application directory.
 *
 * Micrometer is licensed under the Apache License, Version 2.0.
 * See https://github.com/micrometer-metrics/micrometer/blob/main/LICENSE for details.
 */

package org.geoserver.monitor.rest;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

/**
 * Serves Prometheus-format request metrics as a plain servlet instead of a Spring MVC {@code @RestController}.
 *
 * <p>NIVA note: some scrapers (e.g. the OpenTelemetry Collector's Prometheus receiver) send "Accept" headers that
 * GeoServer's REST content negotiation does not resolve correctly, causing a 406 response regardless of the "produces"
 * media type declared on a {@code @RequestMapping}. A plain servlet bypasses Spring MVC's content-negotiation machinery
 * entirely: it ignores the Accept header and always serves {@code text/plain;charset=UTF-8}, so that class of bug
 * cannot occur here.
 */
public class PrometheusMetricsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        WebApplicationContext context =
                WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        PrometheusMeterRegistry registry = context.getBean(PrometheusMeterRegistry.class);

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(registry.scrape());
    }
}
