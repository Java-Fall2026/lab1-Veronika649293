package ua.shelter.web;

import jakarta.servlet.DispatcherType;
import jakarta.validation.Validator;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import ua.shelter.io.DataLoader;
import ua.shelter.io.JacksonConfig;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;

import java.util.EnumSet;
import java.util.Objects;

/**
 * Embedded Jetty 12 HTTP server exposing the Animal Shelter REST API.
 */
public class ApiServer {

    private final Server server;
    private final ServerConnector connector;

    public ApiServer(int port, AnimalRepository animals, CareScheduleRepository schedules) {
        Objects.requireNonNull(animals, "AnimalRepository must not be null");
        Objects.requireNonNull(schedules, "CareScheduleRepository must not be null");

        this.server = new Server();
        this.connector = new ServerConnector(server);
        this.connector.setPort(port);
        this.server.addConnector(connector);

        Validator validator = DataLoader.createDefaultValidator();
        JsonSupport jsonSupport = new JsonSupport(JacksonConfig.createJsonMapper(), validator);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath("/");

        EnumSet<DispatcherType> dispatchers = EnumSet.of(DispatcherType.REQUEST);
        context.addFilter(new FilterHolder(new RequestLoggingFilter()), "/*", dispatchers);
        context.addFilter(new FilterHolder(new ErrorHandlingFilter(jsonSupport)), "/*", dispatchers);

        context.addServlet(new ServletHolder(new AnimalServlet(animals, jsonSupport)), "/api/animals/*");
        context.addServlet(new ServletHolder(new CareScheduleServlet(schedules, jsonSupport)), "/api/schedules/*");
        context.addServlet(new ServletHolder(new NotFoundServlet()), "/*");

        this.server.setHandler(context);
    }

    public void start() throws Exception {
        server.start();
    }

    public void stop() throws Exception {
        server.stop();
    }

    public int port() {
        return connector.getLocalPort();
    }
}