package vsu.cs.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vsu.cs.AppContainer;
import vsu.cs.config.DatabaseConfig;
import vsu.cs.db.datasource.HikariDataSourceFactory;
import vsu.cs.domain.Car;
import vsu.cs.domain.Client;
import vsu.cs.exception.RepositoryException;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
class AppContextListenerIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("autoservice")
            .withUsername("autoservice")
            .withPassword("autoservice");

    @Test
    @DisplayName("Стартует на реальной БД: пул, миграции, CRUD через фасады")
    void startsAgainstRealDatabase() {
        ServletContext context = FakeServletContext.create();

        AppContextListener listener = new AppContextListener() {
            @Override
            protected DataSource createDataSource(DatabaseConfig ignored) {
                return new HikariDataSourceFactory().create(new DatabaseConfig(
                        POSTGRES.getJdbcUrl(),
                        POSTGRES.getUsername(),
                        POSTGRES.getPassword(),
                        5));
            }
        };

        listener.contextInitialized(new ServletContextEvent(context));

        AppContainer container = (AppContainer) context.getAttribute(AppContextListener.CONTAINER_ATTRIBUTE);
        assertNotNull(container);

        Client client = container.clientFacade.create("Иван", "+79990001122", "ivan@mail.ru");
        assertNotNull(client.getId());
        assertEquals(1, container.clientFacade.getAll().size());

        Car car = container.carFacade.create(client.getId(), "Lada", "Vesta", "А123ВС77", 2020);
        assertNotNull(car.getId());
        assertEquals(1, container.carFacade.getByClient(client.getId()).size());

        listener.contextDestroyed(new ServletContextEvent(context));

        assertNull(context.getAttribute(AppContextListener.CONTAINER_ATTRIBUTE));
        assertThrows(RepositoryException.class, () -> container.clientFacade.getAll());
    }

    private static final class FakeServletContext implements InvocationHandler {

        private final Map<String, Object> attributes = new HashMap<>();

        static ServletContext create() {
            return (ServletContext) Proxy.newProxyInstance(
                    AppContextListenerIntegrationTest.class.getClassLoader(),
                    new Class<?>[]{ServletContext.class},
                    new FakeServletContext());
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            return switch (method.getName()) {
                case "setAttribute" -> {
                    attributes.put((String) args[0], args[1]);
                    yield null;
                }
                case "getAttribute" -> attributes.get((String) args[0]);
                case "removeAttribute" -> {
                    attributes.remove((String) args[0]);
                    yield null;
                }
                case "log" -> null;
                case "toString" -> "FakeServletContext";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            };
        }
    }
}
