# Auto Service

REST API автосервиса: клиенты, машины, заказ-наряды и позиции работ.
Общение только по HTTP в JSON, без фронтенда. То же приложение умеет работать
консолью — оба интерфейса ходят в один и тот же слой бизнес-логики.

## Стек

- Java 21, Gradle (wrapper)
- Jakarta Servlet 6.0, Apache Tomcat 10.1
- Jackson (JSON)
- PostgreSQL 16, Liquibase (миграции), HikariCP (пул)
- JUnit 5, Mockito, Testcontainers

## Запуск

### Docker (рекомендуется)

```bash
docker compose up -d --build
```

- API: <http://localhost:8080/api/ping>
- Swagger UI: <http://localhost:8080/swagger/index.html>
- Postgres: `localhost:5433`

Порт приложения задаётся `APP_PORT` (по умолчанию 8080), порт базы — `POSTGRES_PORT`.

### IDEA + Tomcat

1. `Run → Edit Configurations → + → Tomcat Server → Local`
2. Tomcat Home: путь к распакованному Tomcat 10.1
3. Deployment: артефакт `autoservice:war exploded`, Application context: `/`
4. Environment variables:

```
DB_URL=jdbc:postgresql://localhost:5433/autoService
DB_USER=autoService
DB_PASSWORD=autoService
DB_MAX_POOL_SIZE=10
APP_STORAGE=jdbc
```

### Консоль

```bash
docker compose up -d db
./gradlew run        # Windows: gradlew.bat run
```

Консольный режим читает `.env` из корня проекта (пример — `.env.example`).

## Swagger

- yaml: [`src/main/webapp/openapi.yaml`](src/main/webapp/openapi.yaml)
- UI: <http://localhost:8080/swagger/index.html>


## Тесты

```bash
./gradlew test
```

- Юнит-тесты: сервисы, DTO, JSON, сервлеты на моках.
- Интеграционные (Testcontainers): JDBC-репозитории, миграции, `AppContextListener` на реальном PostgreSQL - требуется запущенный Docker.
- Без Docker тесты Testcontainers пропускаются, а не падают.


## Архитектура

```
ui (console) ─┐
              ├─→ facade → service → repository → domain
web (servlet) ┘
```

```
vsu.cs
├── domain/          сущности, Identifiable, OrderStatus
├── repository/      интерфейсы + in-memory и JDBC реализации
├── service/         бизнес-логика и валидация
├── facade/          ClientFacade, CarFacade, WorkOrderFacade
├── dto/
│   ├── console/     запросы/ответы консоли
│   └── web/         запросы/ответы HTTP
├── db/              DataSource, Liquibase, транзакции
├── config/          DatabaseConfig, EnvironmentConfigReader
├── utils/           Validator, PathParser, ParamParser
├── ui/              ConsoleApp, Menu, ConsoleIO, контроллеры
└── web/
    ├── AppContextListener   подъём пула, миграций и AppContainer
    ├── json/                JsonMapper, ApiError
    └── servlets/            BaseJsonServlet, Client/Car/WorkOrder/Ping
```

Сборка зависимостей — `AppFactory` (единственный composition root).
