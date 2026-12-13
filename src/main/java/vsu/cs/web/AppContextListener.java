package vsu.cs.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import vsu.cs.AppContainer;
import vsu.cs.AppFactory;
import vsu.cs.config.DatabaseConfig;
import vsu.cs.config.EnvironmentConfigReader;
import vsu.cs.db.datasource.DataSourceFactory;
import vsu.cs.db.datasource.HikariDataSourceFactory;
import vsu.cs.db.migration.DatabaseMigrator;

import javax.sql.DataSource;

@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String CONTAINER_ATTRIBUTE = "vsu.cs.web.container";

    static final String CHANGELOG_PATH = "db/changelog/db.changelog-master.yaml";

    private DataSource dataSource;
    private final EnvironmentConfigReader configReader = new EnvironmentConfigReader();

    public static AppContainer container(ServletContext context) {
        return (AppContainer) context.getAttribute(CONTAINER_ATTRIBUTE);
    }

    @Override
    public void contextInitialized(ServletContextEvent event) {
        AppContainer container = this.createContainer();
        event.getServletContext().setAttribute(CONTAINER_ATTRIBUTE, container);
    }

    protected AppContainer createContainer() {
        if ("memory".equalsIgnoreCase(this.storageMode())) {
            return AppFactory.createInMemory();
        }

        DatabaseConfig config = this.configReader.read();
        DataSource ds = this.createDataSource(config);
        this.dataSource = ds;

        this.migrate(ds);

        return AppFactory.createJdbc(ds);
    }

    protected String storageMode() {
        return this.configReader.storageMode();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (this.dataSource instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception e) {
                event.getServletContext().log("Не удалось закрыть DataSource", e);
            }
        }
        this.dataSource = null;
        event.getServletContext().removeAttribute(CONTAINER_ATTRIBUTE);
    }

    protected DataSource createDataSource(DatabaseConfig config) {
        DataSourceFactory factory = new HikariDataSourceFactory();
        return factory.create(config);
    }

    protected void migrate(DataSource dataSource) {
        new DatabaseMigrator(dataSource, CHANGELOG_PATH).migrate();
    }
}
