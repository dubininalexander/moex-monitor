# moex-monitor

## GigaChat setup

Для работы AI-анализа на экране `details` не храните Basic-ключ в коде.

Поддерживаются три источника конфигурации при сборке, в порядке приоритета:

1. Gradle property `gigachatAuthKey`
2. Переменная окружения `GIGACHAT_AUTH_KEY`
3. Запись `gigachatAuthKey=...` в локальном `local.properties`

Пример для `~/.gradle/gradle.properties`:

```properties
gigachatAuthKey=Basic <ваш_base64_ключ>
```

После этого можно собрать приложение обычной командой:

```bash
./gradlew :app:assembleDebug
```