# Equivalent Integrations Reforged — полный тестовый ModPack

**Minecraft 1.18.2 · Forge 40.3.0 · Java 17**

В комплект входят ProjectE, Applied Energistics 2, Refined Storage, JEI и Equivalent Integrations Reforged. Установщик скачивает закреплённые версии с CurseForge/GitHub и проверяет каждый JAR по Forge metadata и modId.

## Состав

| Мод | Версия | Назначение |
|---|---:|---|
| Equivalent Integrations Reforged | 0.1.0-alpha | Тестируемый мод |
| ProjectE | PE1.0.2 | EMC и трансмутация — обязательная зависимость EI |
| Applied Energistics 2 | 11.7.6 | Система хранения AE2 |
| Refined Storage | 1.10.6 | Альтернативная система хранения |
| Just Enough Items (JEI) | 9.7.1.255 | Зависимость/интеграция рецептов для Refined Storage |

AE2 и Refined Storage могут находиться в одной сборке; это два варианта хранения.

## Установка

1. Установи Minecraft **1.18.2 / Forge 40.3.0** и Java **17**.
2. Скачай ZIP из последнего успешного GitHub Actions запуска **Build Test ModPack** или скачай папку Game ModPack из репозитория.
3. Распакуй её и запусти PowerShell в этой папке:
   powershell -ExecutionPolicy Bypass -File .\install-modpack.ps1
4. Скрипт загрузит все пять JAR в локальную папку mods, проверит структуру архива и внутренний modId.
5. Скопируй JAR из этой папки в .minecraft\mods нужного профиля Forge.

Для установки сразу в папку игры:
   powershell -ExecutionPolicy Bypass -File .\install-modpack.ps1 -ModsDirectory "$env:APPDATA\.minecraft\mods"

Если в целевой папке уже есть другая версия того же мода, установщик переместит её в mods\backup-before-modpack-update, чтобы Forge не загрузил две версии одного мода. Для принудительной повторной загрузки используй -Force.

## Зависимости

- Equivalent Integrations Reforged → ProjectE — обязательная зависимость, объявленная в mods.toml.
- Refined Storage 1.10.6 → JEI 9.7.1+; включён JEI 9.7.1.255.
- Для выбранных файлов AE2 11.7.6 и ProjectE PE1.0.2 дополнительных обязательных CurseForge-модов не указано.
- Forge и Java устанавливаются отдельно.
- Mike's Mods Lib была зависимостью upstream-версии 1.12.2, но текущий порт 1.18.2 её не использует и не объявляет.
- Common Capabilities/Cyclops Core не добавлены: текущая версия порта не объявляет их обязательными runtime-зависимостями.

## Важное замечание о совместимости

Наличие AE2 и Refined Storage в ModPack обеспечивает установку обеих систем хранения, но **не доказывает завершённую прямую EMC-интеграцию** с ними. Адаптеры и поведение сети необходимо отдельно реализовать/проверить в коде и в игре. Сам факт установки модов не равен готовой связке.

## Ссылки

- [Applied Energistics 2 — AE2 11.7.6](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2/files/4733112)
- [Refined Storage — 1.10.6](https://www.curseforge.com/minecraft/mc-mods/refined-storage/files/4902316)
- [ProjectE — PE1.0.2](https://www.curseforge.com/minecraft/mc-mods/projecte/files/4860857)
- [JEI — 9.7.1.255](https://www.curseforge.com/minecraft/mc-mods/jei/files/3940240)
- [Forge 1.18.2](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.18.2.html)
