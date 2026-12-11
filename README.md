# Список покупок

Командный проект (team 36) Яндекс Практикума: приложение для списков покупок.

- [Техническое задание](https://practicum-for-students.yonote.ru/share/9e554e0e-dc98-4be8-9ab7-3a43ab334a99/doc/tehnicheskoe-zadanie-spisok-pokupok-0PQjOOzCOC)
- [Доска задач](https://github.com/orgs/Practicum-OP/projects/8)
- [Архитектура](docs/architecture.md)
- [Правила разработки](CONTRIBUTING.md): именование, общие файлы, ветки, коммиты

## Стек

- Kotlin, Jetpack Compose, Material 3, MVI
- Room, DataStore Preferences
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
