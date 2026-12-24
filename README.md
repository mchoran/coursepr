# coursepr - сервис бронирования переговорных комнат

Учебный Spring Boot сервис для управления переговорными и бронированиями.

## Возможности

- CRUD переговорных комнат (удаление = деактивация)
- Поиск свободных комнат на интервал
- Создание, перенос, поиск и отмена бронирований
- Защита от пересечений по времени
- Проверка вместимости, длительности и активности комнаты

## Стек

- Java 21, Spring Boot 3.4
- Spring Web, Validation, Data JPA
- PostgreSQL 16
- Liquibase
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, MockMvc, Testcontainers
- JaCoCo

## Быстрый старт

1. Запустите PostgreSQL:

```bash
docker compose up -d
```

2. Запустите приложение:

```bash
mvn spring-boot:run
```

3. Откройте документацию:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Параметры БД по умолчанию заданы в `src/main/resources/application.yml`:

- URL: `jdbc:postgresql://localhost:5432/coursepr`
- пользователь / пароль: `coursepr` / `coursepr`

## Тесты и покрытие

Интеграционные тесты поднимают PostgreSQL через Testcontainers, поэтому Docker должен быть запущен.

```bash
mvn test
```

Отчёт JaCoCo: `target/site/jacoco/index.html`

Требования сборки:

- покрытие строк не ниже 80%
- покрытие ветвлений не ниже 70%
- unit-тестов больше, чем интеграционных

## Документация

Подробное описание API, правил бронирования и архитектуры: [docs/DOCUMENTATION.md](docs/DOCUMENTATION.md)
