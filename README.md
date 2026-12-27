# Список покупок

Командный проект (team 36) Яндекс Практикума: приложение для списков покупок.

- [Техническое задание](https://practicum-for-students.yonote.ru/share/9e554e0e-dc98-4be8-9ab7-3a43ab334a99/doc/tehnicheskoe-zadanie-spisok-pokupok-0PQjOOzCOC)
- [Макет в Figma](https://www.figma.com/design/n84usOH28EjTrPXrfCzM3q/%D0%9F%D1%80%D0%B0%D0%BA%D1%82%D0%B8%D0%BA%D1%83%D0%BC-%D0%9E%D0%9F-%D0%A1%D0%BF%D0%B8%D1%81%D0%BE%D0%BA-%D0%BF%D0%BE%D0%BA%D1%83%D0%BF%D0%BE%D0%BA)
- [Доска задач](https://github.com/orgs/Practicum-OP/projects/8)
- [Архитектура](docs/architecture.md)
- [Авторизация](docs/auth.md): API стенда, сессия, экраны
- [Правила разработки](CONTRIBUTING.md): именование, общие файлы, ветки, коммиты

## Стек

- Kotlin, Jetpack Compose, Material 3, MVI
- Room, DataStore Preferences
- Retrofit, OkHttp - авторизация через [учебный стенд](https://iliavoskoboinikov.github.io/auth-stand-docs/) (Epic 5)
- Koin
- Navigation Compose, kotlinx-serialization
- Coroutines, Flow
- detekt, GitHub Actions
- minSdk 26, targetSdk 36

## Сборка

Нужен JDK 17 (подойдёт JBR из Android Studio).

```bash
./gradlew assembleDebug   # собрать debug APK
./gradlew test            # юнит-тесты
./gradlew build           # все варианты + lint + юнит-тесты
```

## Релизная сборка

`assembleRelease` собирает APK с R8 (`minify` + `shrinkResources`). Без ключа получится неподписанный `app-release-unsigned.apk`.

Для подписи положи keystore в корень проекта (`*.jks` в `.gitignore`) и добавь в `local.properties`:

```properties
release.storeFile=release.jks
release.storePassword=...
release.keyAlias=...
release.keyPassword=...
```

Вместо `local.properties` можно задать переменные окружения `RELEASE_STOREFILE`, `RELEASE_STOREPASSWORD`, `RELEASE_KEYALIAS`, `RELEASE_KEYPASSWORD`.

Правила R8 для модуля - в его `consumer-rules.pro`, подключаются автоматически. Room, Koin, Navigation и kotlinx-serialization приносят свои правила сами. После подключения сети (Epic 5) release-сборку проверяем запросом к стенду: DTO и Retrofit-интерфейсы должны пережить R8.
