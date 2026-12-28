# Equivalent Integrations Reforged — тестовый ModPack

**Назначение:** тестирование Equivalent Integrations Reforged на Minecraft **1.18.2**.

## Совместимое окружение

- Minecraft: `1.18.2`
- Minecraft Forge: `1.18.2 - 40.3.0` (Recommended)
- Java: `17` или новее
- ProjectE: `1.18.2 - PE1.0.2`
- Equivalent Integrations Reforged: `0.1.0-alpha` (development build)

## Состав

| Мод | Версия | Назначение |
|---|---|---|
| Equivalent Integrations Reforged | 0.1.0-alpha | Тестируемый мод |
| ProjectE | 1.18.2-PE1.0.2 | Обязательная зависимость |

Других обязательных модов в `mods.toml` нашего мода не объявлено. В готовом ZIP из GitHub Actions оба JAR-файла уже будут находиться в `mods`.

## Установка в уже установленный Minecraft Forge

1. Убедись, что у тебя установлен профиль **Minecraft 1.18.2 / Forge 40.3.0**.
2. Скачай готовый архив **Equivalent Integrations Reforged Test ModPack** из раздела Actions → последний успешный запуск workflow **Build Test ModPack** → Artifacts.
3. Распакуй архив.
4. Открой папку игры `.minecraft\mods`.
5. Скопируй **все JAR-файлы** из папки `mods` архива в `.minecraft\mods`.
6. Запусти Minecraft через профиль Forge 1.18.2-40.3.0.

Если ты скачал исходную папку из репозитория, а не готовый Actions-архив, запусти `install-modpack.ps1` для загрузки ProjectE и скачай JAR нашего мода из последнего успешного Build workflow.

## Официальные загрузки

- [ProjectE — точный файл 1.18.2 PE1.0.2 на CurseForge](https://www.curseforge.com/minecraft/mc-mods/projecte/files/4860857)
- [CurseForge App](https://www.curseforge.com/download/app)
- [Minecraft Forge 1.18.2 — официальная страница версий](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.18.2.html) — выбрать **Recommended 40.3.0**, Installer.

## Важно для тестирования

Это development-сборка, а не финальный релиз. GitHub Actions успешно собрал JAR, но полноценная проверка запуска в игровом клиенте ещё не выполнена. При первом запуске проверь создание мира и блоки/предметы Chamber, Disassembler, Generator и Conjuration Assembler. При ошибке приложи `logs/latest.log` и crash-report.

Не устанавливай одновременно другую версию ProjectE: в `mods` должен находиться один файл ProjectE, именно `PE1.0.2`.
