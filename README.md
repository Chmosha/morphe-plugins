# Spotify Home Cleaner (Morphe Patch)

Патч для **Morphe Manager** (Android `com.spotify.music`), который очищает главную страницу Spotify от регионального и навязанного контента (Индия: Haryanvi, Kollywood, Tollywood, Bollywood, Punjabi, Tamil, Telugu, I-POP, локальных чартов, популярных артистов/альбомов региона, а также общих полок вроде `Music for concentration`).

## Что делает патч

Патч перехватывает модели главной страницы (`com.spotify.casita.v1.resolved.HomeStructure`, `homeapi/proto/HomeStructure` и `com.spotify.casita.v1.resolved.Provided`) без привязки к обфусцированным именам `Lp/...`:

1. **Региональный контент (`hideRegionalContent`)** — удаляет карточки и полки с индийскими/региональными плейлистами, языками, артистами и индийской письменностью (Devanagari, Tamil, Telugu, Gurmukhi и др.). Если после фильтрации карточек полка становится пустой (например, `Recommended for you`), она скрывается целиком.
2. **Региональные чарты и популярное (`hideDiscoveryShelves`)** — скрывает полки `Charts`, `Popular albums and singles`, `Popular artists`, `Popular radio`, `Trending now near you`, `Trending songs` (и их русские аналоги).
3. **Общие редакционные полки (`hideEditorialShelves`)** — скрывает `Music for concentration`, `Focus`, `Mood`, `Sleep` и т.п.
4. **Featured Charts (`hideAllFeaturedCharts`)** — по умолчанию выключено: оставляет саму секцию `Featured Charts` с `Top 50 Global` и `Top Songs Global`, убирая из неё только `Top 50 India` и `Top Songs India`. Если включить опцию, скрывает `Featured Charts` полностью.
5. **Свои списки (`customBlockedSections`, `customBlockedKeywords`)** — дополнительные названия полок и ключевые слова/артисты через запятую прямо в настройках патча в Morphe Manager.

Личные секции (`Made for you`, `Jump back in`, `Recently played`, `Your top mixes`, `More like ...` и верхние Shortcuts) не затрагиваются.

## Сборка

### Вариант 1: Через GitHub Actions (проще всего)
1. Загрузите содержимое этой папки в свой репозиторий на GitHub.
2. Откройте вкладку **Actions** → запустится workflow `Build Morphe Patches`.
3. Скачайте готовый `.mpp` и `patches-list.json` из Artifacts (или подключите репозиторий в Morphe Manager).

### Вариант 2: Локально через Gradle
Требуются **JDK 21**, **Android SDK** и **Gradle 9.9.3** (а также `GITHUB_ACTOR` и `GITHUB_TOKEN` с правом `read:packages` для `maven.pkg.github.com/MorpheApp/registry`):

```bash
gradle :patches:generatePatchesList :patches:checkAndroidApi --no-daemon
```

Готовый файл патча появится в `patches/build/libs/`.
