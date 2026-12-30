# Учебный центр — система обучения сотрудников

Веб-приложение, в котором компания обучает сотрудников и проверяет их знания:
регистрация, курсы с уроками, назначение обучения со сроком, итоговый тест с автооценкой,
обратная связь (отзыв сотрудника и комментарий менеджера) и отчёты с выгрузкой в CSV.

- **Презентация:** https://claude.ai/artifact/W2SmjB5e6jxL7FUEw8w3rG
- **Требования, роли, сценарии, что не вошло:** [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)
- **Как работали, AI-инструменты, ручные правки:** [docs/AI_USAGE.md](docs/AI_USAGE.md)
- **Скриншоты:** [docs/screenshots](docs/screenshots)
- **Спецификации (OpenSpec):** [openspec/specs](openspec/specs), история изменений — [openspec/changes/archive](openspec/changes/archive)

Стек: Java 17, Spring Boot 4.2 (Web MVC, Security, Data JPA, Validation, Actuator), Thymeleaf,
PostgreSQL 16, Flyway, H2 (тесты и локальный профиль), Maven, Docker Compose.

## Запуск на чистой машине

### Вариант 1. Docker Compose (рекомендуется)

Нужны только Git и Docker (Docker Desktop или Docker Engine с плагином compose).

```bash
git clone https://github.com/Beybit94/employee-training-system.git
cd employee-training-system
docker compose up --build
```

Первая сборка скачивает зависимости Maven и занимает несколько минут. Когда в логе появится
`Started TrainingApplication`, откройте http://localhost:8080.

Поднимаются два контейнера: `db` (PostgreSQL 16, данные в volume `pgdata`) и `app`.
Схему создаёт Flyway, демо-данные загружаются при первом старте на пустой базе.

Проверка: `curl http://localhost:8080/actuator/health` → `{"status":"UP"}`.

Остановить: `docker compose down`. Остановить и удалить данные: `docker compose down -v`.

### Вариант 2. Без Docker, на встроенной базе H2

Нужен JDK 17+ (Maven ставить не нужно — в репозитории есть Maven Wrapper).

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

На Windows — `mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local`.
Профиль `local` использует H2 в памяти: данные живут, пока запущено приложение.

### Вариант 3. Jar против своего PostgreSQL

```bash
./mvnw package -DskipTests
DB_URL=jdbc:postgresql://localhost:5432/training DB_USER=training DB_PASSWORD=training \
  java -jar target/training-0.0.1-SNAPSHOT.jar
```

### Переменные окружения

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/training` | JDBC-адрес базы |
| `DB_USER` / `DB_PASSWORD` | `training` / `training` | Учётка базы |
| `PORT` | `8080` | HTTP-порт |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD` | `admin@company.local` / `Admin123!` | Администратор, создаётся при старте, если его нет |
| `APP_DEMO_DATA_ENABLED` | `true` | Загружать демо-данные в пустую базу |
| `APP_DEMO_PASSWORD` | `Demo123!` | Пароль всех демо-пользователей |

Для реального использования задайте свои `APP_ADMIN_PASSWORD` и `APP_DEMO_DATA_ENABLED=false`.

## Учётные записи для входа

| Роль | E-mail | Пароль | Что посмотреть |
|---|---|---|---|
| Администратор | `admin@company.local` | `Admin123!` | «Пользователи»: смена ролей, блокировка; плюс всё, что доступно менеджеру |
| Менеджер обучения | `manager@company.local` (Ольга Смирнова) | `Demo123!` | Курсы и тесты, назначения, разбор попыток, отчёты и CSV |
| Сотрудник | `ivanov@company.local` (Иван Иванов) | `Demo123!` | 2 курса пройдены, «Стандарты обслуживания» в процессе — можно пройти тест |
| Сотрудник | `petrova@company.local` (Анна Петрова) | `Demo123!` | ИБ не пройден (попытки исчерпаны), «Стандарты обслуживания» просрочены |
| Сотрудник | `sidorov@company.local` (Сергей Сидоров) | `Demo123!` | ИБ: одна неудачная попытка, ещё есть попытки |
| Сотрудник | `kuznetsova@company.local` (Мария Кузнецова) | `Demo123!` | ИБ пройден на 80%, есть комментарий менеджера |
| Сотрудник | `popov@company.local` (Дмитрий Попов) | `Demo123!` | Онбординг начат и просрочен, ИБ ещё не начат |

Ещё два демо-сотрудника с тем же паролем: `volkova@company.local`, `morozov@company.local`.
Можно зарегистрировать нового пользователя на странице входа — он получит роль «Сотрудник».

### Демо-данные

- 3 опубликованных курса: «Информационная безопасность для сотрудников» (проходной балл 80%, 3 попытки, 5 вопросов),
  «Стандарты обслуживания клиентов» (70%, 2 попытки), «Онбординг: знакомство с компанией» (60%, 3 попытки);
  черновик «Охрана труда в офисе».
- Назначения во всех статусах: назначено, в процессе, пройдено, не пройдено, отменено; есть просроченные.
- Попытки теста, отзывы сотрудников, комментарий менеджера — отчёты сразу не пустые.
- Подразделения: HR, Продажи, Разработка, Поддержка, Бухгалтерия.

Демо-данные загружаются, только если в базе ещё нет курсов, поэтому повторный старт ничего не дублирует.

## Базовый сценарий за 5 минут

1. Войти менеджером → «Курсы» → открыть «Онбординг» → посмотреть уроки и вопросы теста.
2. «Назначения» → «Назначить обучение» → выбрать сотрудника или подразделение, срок.
3. Войти сотрудником → «Моё обучение» → открыть курс, отметить уроки «Изучено» → пройти тест → оставить отзыв.
4. Снова менеджером → карточка назначения: попытки с ответами, комментарий, доп. попытка → «Отчёты» → CSV.

## Тесты

```bash
./mvnw test
```

42 теста на H2 (профиль `test`): сервисы и бизнес-правила, оценка теста, права доступа,
загрузка демо-данных и `PageCrawlSmokeTest` — обход всех ссылок приложения под каждой ролью
на демо-данных с проверкой, что нет ошибок 500.

### Сквозной сценарий в браузере (необязательно)

Папка [e2e](e2e) — скрипты на puppeteer-core для headless Chromium/Brave против запущенного приложения:
регистрация → назначение → обучение → тест → отзыв → отчёт.

```bash
cd e2e && npm install
BASE=http://localhost:8080 DEMO_PASS='Demo123!' BROWSER=/usr/bin/chromium node e2e.js /tmp
```

`shots.js` (нужен ещё `ADMIN_PASS`) снимает скриншоты для `docs/screenshots`.

## Структура

```
src/main/java/com/example/training/
  user/        регистрация, вход, пользователи и роли
  course/      курсы и уроки
  assignment/  назначения, прогресс, «Моё обучение»
  testing/     вопросы, попытки, автооценка
  feedback/    отзывы и комментарии менеджера
  report/      отчёты и CSV
  demo/        демо-данные
  config/ web/ common/
src/main/resources/db/migration  миграции Flyway V1–V5
openspec/                        спецификации и архив изменений
```
