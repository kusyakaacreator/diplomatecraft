# DiplomateCraft

Forge-мод для Minecraft 1.20.1 (Java 17): политическая система — партии, выборы, парламент, законы.

**Версия 1.0.0:** политические партии (создание, вступление, выход, сохранение данных), блок
Political Registry с GUI, предметы Political Document, Party Registration Form, Government Document,
8 языков (en, ru, uk, zh, es, pt, fr, pl).

## Как получить .jar

### Вариант 1 — через GitHub (ничего устанавливать не нужно)
1. Загрузите проект в репозиторий (должна быть папка `.github/workflows/build.yml`).
2. Откройте вкладку **Actions** → запуск **Build mod** → дождитесь зелёной галочки.
3. Внутри запуска внизу, в разделе **Artifacts**, скачайте `DiplomateCraft-jar`.
   В архиве лежит `diplomatecraft-1.0.0.jar` — его кладут в папку `mods`.

### Вариант 2 — локально
1. Установите Java 17.
2. Скопируйте `gradlew`, `gradlew.bat` и папку `gradle/wrapper/` из Forge MDK 1.20.1 (47.x) в корень проекта
   (или установите Gradle 8.1.1 и используйте команду `gradle`).
3. `./gradlew build` → `build/libs/diplomatecraft-1.0.0.jar`.
4. Тестовый запуск: `./gradlew runClient`.

## Структура кода
```
com.diplomatecraft
├── DiplomateCraft          точка входа
├── registry/               ModBlocks, ModItems, ModMenus, ModCreativeTabs
├── block/                  PoliticalRegistryBlock
├── item/                   DescribedItem, DescribedBlockItem
├── menu/                   PoliticalRegistryMenu
├── party/                  Party, PartyData (SavedData), PartyService (серверные проверки), PartyInfo ...
├── network/                ModNetwork и пакеты (create / join / leave / sync)
└── client/                 экран PoliticalRegistryScreen, GovButton, клиентское состояние
```
Новые системы (выборы, парламент и т.д.) добавляются отдельными пакетами рядом с `party`.

## Текстуры
Все текстуры генерируются скриптом `tools/generate_textures.py` (нужен Pillow):
`python3 tools/generate_textures.py`.
