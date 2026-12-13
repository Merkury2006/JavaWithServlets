package vsu.cs.web;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.AppContainer;
import vsu.cs.config.DatabaseConfig;
import vsu.cs.exception.RepositoryException;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppContextListenerTest {

    @Test
    @DisplayName("На старте публикует AppContainer в ServletContext")
    void publishesContainer() {
        HikariDataSource dataSource = mock(HikariDataSource.class);
        ServletContext context = mock(ServletContext.class);

        new TestListener(dataSource).contextInitialized(eventFor(context));

        verify(context).setAttribute(eq(AppContextListener.CONTAINER_ATTRIBUTE), any(AppContainer.class));
    }

    @Test
    @DisplayName("На остановке закрывает пул и убирает контейнер из контекста")
    void closesDataSourceOnShutdown() throws Exception {
        HikariDataSource dataSource = mock(HikariDataSource.class);
        ServletContext context = mock(ServletContext.class);

        AppContextListener listener = new TestListener(dataSource);
        listener.contextInitialized(eventFor(context));
        listener.contextDestroyed(eventFor(context));

        verify(dataSource).close();
        verify(context).removeAttribute(AppContextListener.CONTAINER_ATTRIBUTE);
    }

    @Test
    @DisplayName("Ошибка при закрытии пула логируется, но остановку не роняет")
    void survivesFailureWhileClosingDataSource() throws Exception {
        HikariDataSource dataSource = mock(HikariDataSource.class);
        doThrow(new IllegalStateException("boom")).when(dataSource).close();
        ServletContext context = mock(ServletContext.class);

        AppContextListener listener = new TestListener(dataSource);
        listener.contextInitialized(eventFor(context));
        listener.contextDestroyed(eventFor(context));

        verify(context).log(anyString(), any(Throwable.class));
    }

    @Test
    @DisplayName("Если миграции упали, контейнер не публикуется")
    void doesNotPublishContainerWhenMigrationFails() {
        HikariDataSource dataSource = mock(HikariDataSource.class);
        ServletContext context = mock(ServletContext.class);

        AppContextListener listener = new TestListener(dataSource) {
            @Override
            protected void migrate(DataSource dataSource) {
                throw new RepositoryException("миграции упали", new IllegalStateException("db down"));
            }
        };

        assertThrows(RepositoryException.class, () -> listener.contextInitialized(eventFor(context)));
        verify(context, never()).setAttribute(anyString(), any());
    }

    @Test
    @DisplayName("APP_STORAGE=memory поднимает контейнер без DataSource и миграций")
    void startsInMemoryMode() {
        ServletContext context = mock(ServletContext.class);

        AppContextListener listener = new AppContextListener() {
            @Override
            protected String storageMode() {
                return "memory";
            }

            @Override
            protected DataSource createDataSource(DatabaseConfig config) {
                throw new AssertionError("В memory-режиме DataSource не создаётся");
            }
        };

        listener.contextInitialized(eventFor(context));
        verify(context).setAttribute(eq(AppContextListener.CONTAINER_ATTRIBUTE), any(AppContainer.class));

        listener.contextDestroyed(eventFor(context));
        verify(context).removeAttribute(AppContextListener.CONTAINER_ATTRIBUTE);
    }

    private static ServletContextEvent eventFor(ServletContext context) {
        ServletContextEvent event = mock(ServletContextEvent.class);
        when(event.getServletContext()).thenReturn(context);
        return event;
    }

    private static class TestListener extends AppContextListener {
        private final DataSource dataSource;

        private TestListener(DataSource dataSource) {
            this.dataSource = dataSource;
        }

        @Override
        protected DataSource createDataSource(DatabaseConfig config) {
            return dataSource;
        }

        @Override
        protected void migrate(DataSource dataSource) {
        }
    }
}
