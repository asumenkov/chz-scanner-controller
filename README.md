# CHZ Scanner Controller

**Система сканирования кодов маркировки «Честный ЗНАК»** — десктопное Java 17 приложение для распознавания DataMatrix-кодов маркировки (GS1), их разбора, валидации, проверки в системе «Честный ЗНАК» и отправки результата в 1С.

Проект представляет собой рабочий прототип (MVP) поста сканирования: захват видео, декодирование, GS1-парсинг, структурная валидация и аудит полностью реализованы; интеграции с реальными API «Честного знака» и 1С пока выполнены через моки (интерфейсы готовы под боевые реализации).

## Архитектура конвейера

```
IP-камера → Capture → Decode (ZXing) → Parse (GS1 AI) → Validate → ЧЗ-проверка → Отправка в 1С
                                                                        ↘ Audit (JSON/CSV лог)
```

Каждая стадия конвейера работает в отдельном потоке и обменивается данными через блокирующие очереди (`app/Pipeline`). Реализована дедупликация кодов (повторный тот же код игнорируется в течение 30 секунд) и фильтр не-GS1 штрихкодов.

## Модули

| Модуль | ArtifactId | Назначение |
|---|---|---|
| `core` | `core` | Общие интерфейсы (`Decoder`, `Gs1Parser`, `KmValidator`, `ChzClient`, `OnesClient`, `AuditLogger`), модели (`DecodedCode`, `ParsedKm`, `CheckResult`, `AuditRecord`), `Result<T,E>`, исключения, `PipelineMonitor` (JavaFX-свойства для UI) |
| `capture` | `capture` | `IpCameraCapture` — захват видеопотока с IP-камеры через JavaCV/FFmpeg (1280×720, ~15 fps) |
| `decoder` | `decoder` | `ZxingDecoder` — распознавание штрихкодов DataMatrix (режим GS1) библиотекой ZXing |
| `parser` | `parser` | `Gs1ParserImpl` — разбор строки по Application Identifiers: `01` GTIN, `21` серийный номер, `10` партия, `17` срок годности, `91` ключ проверки, `92` криптохвост, `93` доп. идентификатор; обработка FNC1 и GS-разделителей (спецификация: `docs/gs1-ai-spec.md`) |
| `validator` | `validator` | `KmValidatorImpl` — структурная валидация КМ: длина GTIN = 14, только цифры, контрольная сумма GTIN, длина серийного номера 1–13 и т. д. |
| `chz-client` | `chz-client` | Клиент API «Честный ЗНАК»; сейчас — `MockClient` (FOUND / NOT_FOUND / ERROR) |
| `ones-client` | `ones-client` | Клиент отправки результатов в 1С; сейчас — `MockOnesClient` |
| `audit` | `audit` | `FileAuditLogger` — журналирование этапов (DECODE / PARSE / VALIDATE / CHZ_CHECK / SENT_TO_1C) в файл `audit.log` в формате JSON или CSV |
| `app` | `app` | Сборка конвейера: пакетный режим CLI (`Main`) и реалтайм-сканер с JavaFX-интерфейсом (`GuiApp` + `Pipeline`) |

## Требования

- **JDK 17+**
- **Maven 3.8+**
- Для GUI-режима — JavaFX 17 (подключается автоматически как зависимость Maven)
- Для захвата с камеры — JavaCV/FFmpeg (загружается как зависимость, нативные библиотеки включены в артефакты `javacv-platform`)

## Сборка

```bash
mvn clean install
```

Запуск тестов:

```bash
mvn test
```

## Запуск

### Режим 1: пакетная обработка изображений (CLI)

Обрабатывает все файлы `.jpg`, `.png`, `.jpeg` из указанной папки по полному циклу (decode → parse → validate → ЧЗ → 1С) и печатает сводку (всего / успешно / ошибки).

```bash
java -jar app/target/app-1.0-SNAPSHOT.jar <путь к папке с изображениями> [csv|json]
```

Формат аудита по умолчанию — `json`. Лог пишется в файл `audit.log`.

### Режим 2: реалтайм-сканер с GUI (JavaFX)

```bash
mvn -pl app javafx:run
```

Открывается окно **«Сканер Честный Знак»** со статусом конвейера, статистикой (всего кадров / распознано / отфильтровано не-GS1 / дубликаты), логом последних 50 кодов и панелью последнего распознанного кода (GTIN, Serial, статусы ЧЗ и 1С).

> ⚠️ URL камеры в GUI сейчас задан константой в `GuiApp` (`http://192.168.100.141:8080/video`) — при запуске измените его на адрес вашей камеры/MJPEG-стрима.

## Тестирование

Покрытие unit-тестами (JUnit 5): `core` (Result, PipelineMonitor), `parser` (Gs1ParserImpl, AiRule), `validator` (KmValidatorImpl), `decoder` (ZxingDecoder, в т. ч. синтетические изображения), `audit` (FileAuditLogger), `chz-client` и `ones-client` (моки), `app` (Pipeline, GuiApp — без запуска окна).

```bash
mvn test
```

## Структура проекта

```
chz-scanner-controller/
├── core/          # интерфейсы, модели, Result, monitor
├── capture/       # захват видео с IP-камеры (JavaCV)
├── decoder/       # декодирование DataMatrix (ZXing)
├── parser/        # разбор GS1 Application Identifiers
├── validator/     # структурная валидация КМ
├── chz-client/    # клиент «Честный ЗНАК» (мок)
├── ones-client/   # клиент 1С (мок)
├── audit/         # файловый аудит (JSON/CSV)
├── app/           # CLI + JavaFX GUI, конвейер Pipeline
└── docs/          # спецификация GS1 AI и схемы
```

## Известные ограничения / план развития

- `ChzClient` и `OnesClient` — мок-реализации; требуется подключение боевых API.
- URL камеры захардкожен в `GuiApp` — вынести в конфигурацию.
- Опечатки в именах пакетов модулей `audit`/`chz-client`/`ones-client` (`ru.pronelectronika` вместо `ru.promelectronika`).
- Счётчики статистики конвейера не атомарны.

## Лицензия

Внутренний проект ООО «Промэлектроника».
