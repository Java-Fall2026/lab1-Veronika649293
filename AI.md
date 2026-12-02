# Звіт про використання інструментів AI

## 1. Запит до AI
"як організувати checked-виключення InvalidDataException з двома конструкторами, зчитування CSV через BufferedReader з пропуском битих рядків, multi-catch та логування через SLF4J і Logback у Java 21"

## 2. Що AI запропонував неправильно або не за вимогами завдання:
- AI спочатку зробив `InvalidDataException` підкласом `RuntimeException` (unchecked) і запропонував читати CSV одразу через `Files.readAllLines(Path)` без окремого методу для `Reader`, що ускладнювало написання незалежних від файлів юніт-тестів.
- У конфігурації `build.gradle` AI не додав залежність `junit-platform-launcher` та не налаштував розділення рівнів логування (`WARN` для пропущених рядків CSV та `ERROR` для відсутнього файлу).

## 3. Що було перевірено та виправлено самостійно:
- Переробила `InvalidDataException` на checked-виключення (успадковане від `Exception`), додала перевантажений метод `loadSpecies(Reader)` / `loadKeepers(Reader)` для тестування через `StringReader` та налаштувала окремі рівні логування `INFO`, `WARN` і `ERROR` у `ShelterDataLoader` та моделях.