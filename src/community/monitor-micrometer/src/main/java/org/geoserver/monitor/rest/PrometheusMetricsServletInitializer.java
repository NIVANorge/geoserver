/* (c) 2025 Open Source Geospatial Foundation - all rights reserved
 * This code is licensed under the GPL 2.0 license, available at the root
 * application directory.
 */

package org.geoserver.monitor.rest;

import jakarta.servlet.ServletContainerInitializer;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import java.util.Set;
import org.geoserver.rest.RestBaseController;

/**
 * Registers {@link PrometheusMetricsServlet} directly with the servlet container at
 * {@code /rest/monitor/requests/metrics}, discovered automatically via the standard {@code ServletContainerInitializer}
 * SPI (see {@code META-INF/services}). An exact-path servlet mapping takes precedence over the Spring
 * {@code DispatcherServlet}'s broader mapping for this one path, while every other {@code /rest/**} request is
 * unaffected.
 */
public class PrometheusMetricsServletInitializer implements ServletContainerInitializer {

    @Override
    public void onStartup(Set<Class<?>> classes, ServletContext ctx) throws ServletException {
        ServletRegistration.Dynamic registration =
                ctx.addServlet("prometheusMetricsServlet", new PrometheusMetricsServlet());
        registration.addMapping(RestBaseController.ROOT_PATH + "/monitor/requests/metrics");
        registration.setAsyncSupported(true);
    }
}
