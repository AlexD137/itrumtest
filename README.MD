# Wallet Service

REST API для операций с кошельками с поддержкой высокой нагрузки (1000 RPS).

## Технологии
- Java 17, Spring Boot 3
- PostgreSQL, Liquibase
- Docker, Docker Compose

## Запуск

1. Клонировать репозиторий
2. Создать `.env` файл из `.env.example`
3. Запустить: `docker-compose up --build`

## API Endpoints

- `POST /api/v1/wallet` - операция с кошельком
- `GET /api/v1/wallets/{id}` - получение баланса

## Тестирование
```bash
./gradlew test