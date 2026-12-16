# rajtigo

Сервис управления правами. Владелец пространства создаёт типы ресурсов, разрешения и роли, затем назначает роли пользователям. Например, можно разрешить редактирование одного рецепта, не выдавая права на все остальные.

Для входа нужен `access_token` из [autentigo](https://github.com/Chipa22/autentigo). Сам [recepto](https://github.com/Chipa22/recepto) пока проверяет авторство рецепта самостоятельно. Назначение роли в rajtigo не позволит изменить чужой рецепт через recepto.

## Запуск

В корне проекта выполните `Copy-Item .env.example .env` в PowerShell или `cp .env.example .env` в Linux и macOS.

1. Перенесите в `.env` значения `JWT_PUBLIC_KEY_PEM` и `JWT_ISSUER` из настроек autentigo. Нужен только открытый ключ.
2. Укажите в `JWT_AUDIENCE` одно значение из `JWT_ACCESS_AUDIENCES` сервиса autentigo. По умолчанию подходит `api`.
3. До первого запуска задайте пароли `POSTGRES_PASSWORD` и `POSTGRES_ADMIN_PASSWORD`. Настройки `NAMESPACE_OWNERSHIP_*` определяют служебную роль владельца. Для локального запуска оставьте значения из примера.

```sh
docker compose up --build -d
docker compose logs -f app
```

Когда откроется [Swagger UI](http://localhost:8081/v1/docs/), таблицы уже будут созданы. Для остановки используйте `docker compose down`. PostgreSQL доступна на порту 5433. Сервису выделен порт 8081, чтобы он мог работать одновременно с autentigo на 8080 и recepto на 8082.

## Как назначить первого владельца

Зарегистрируйте пользователя в autentigo и сохраните его `id`. Из папки rajtigo выполните команду, заменив `USER_UUID` на этот идентификатор.

```sh
docker compose exec app java -cp /usr/app/app.jar org.aulune.rajtigo.Cli USER_UUID kitchen
```

Команда назначает пользователя владельцем пространства `kitchen`. Имя пространства может содержать только строчные латинские буквы и нижнее подчёркивание. Например, `my_kitchen` подходит, а `kitchen2` не пройдёт проверку.

## Как выдать право на один рецепт

В Swagger нажмите **Authorize** и вставьте токен доступа владельца. В примере все запросы идут по адресу `http://localhost:8081/v1`.

**1. Создайте тип ресурса** через `POST /resourceTypes`.

```json
{"namespace":"kitchen","name":"recipe","description":"Рецепт"}
```

**2. Добавьте разрешение** через `POST /permissions`.

```json
{"namespace":"kitchen","name":"write","description":"Изменение рецепта","resource_types":["kitchen.recipe"]}
```

**3. Создайте роль** через `POST /roles`.

```json
{"namespace":"kitchen","name":"editor","description":"Редактор","permissions":["kitchen.write"],"resource_types":["kitchen.recipe"]}
```

**4. Назначьте роль** через `POST /grants`. В поле `user` укажите идентификатор второго пользователя из autentigo. Сохраните поле `name` из ответа.

```json
{"user":"USER_UUID","role":"kitchen.editor","resource":{"resource_type":"kitchen.recipe","resource_id":"42"}}
```

**5. Проверьте результат** через `POST /users/{user}:checkPermission`. Подставьте идентификатор второго пользователя в путь.

```json
{"permission":"kitchen.write","resource":{"resource_type":"kitchen.recipe","resource_id":"42"}}
```

Для ресурса 42 поле `granted` должно быть `true`. Если поменять номер на 43, ответ будет `false`, при условии что других прав нет.

Для просмотра назначения используйте `GET /grants/{grant}`, для отзыва — `DELETE /grants/{grant}`. В поле `grant` вставьте часть имени после `grants/`. После отзыва повторите проверку права.

## Сборка без Docker

Установите JDK 21 и sbt 1.11.3. Команда `sbt app/assembly` создаёт исполняемый JAR в `target/scala-3.3.6/`. Перед запуском передайте настройки через окружение процесса и задайте `POSTGRES_URL`, например `jdbc:postgresql://localhost:5433/rajtigo`.

Основа — [ASHGOLDOFFICIAL/rajtigo](https://github.com/ASHGOLDOFFICIAL/rajtigo/tree/c4fbbb9). В этой версии согласованы правила проверки имён в CLI и API, добавлены проверки типа и аудитории токена.
