## Лабораторна робота №6 (Файли, серіалізація та валідація)

### Використання ШІ та промпт
Для налаштування Jackson (JSON + YAML + ISO-дати), Jakarta Validation, створення перехресної анотації `@ValidSchedulePeriod` та побудови `DataLoader` із відбраковкою невалідних записів використовувався чат-асистент на базі LLM. Дослівний промпт:
> *"Implement Lab 6 for my Java 21 Animal Shelter project: add Jackson 2.18.2 (databind, yaml, jsr310) and Hibernate Validator 8.0.1 + Expressly 5.0.0 to build.gradle, create generic FileStorage<T> with DataFormat enum and ISO-8601 dates, add Jakarta Validation annotations + custom cross-field @ValidSchedulePeriod, create DataLoader returning LoadResult with SLF4J logging, AppConfig for app.properties, data files in data/, 10 JUnit 5 @TempDir tests, and updated Main."*

### Помилки та недоліки ШІ, які довелося виправляти самостійно
1. **Серіалізація службових гетерів (`createdAt`, `scheduleKey`):** у першому варіанті Jackson намагався серіалізувати успадковане поле `createdAt` з `BaseEntity` та обчислюваний метод `getScheduleKey()`, через що при повторному зчитуванні об'єкти мали нові мітки часу або невідомі властивості. Додано `@JsonIgnore` на `getCreatedAt()` і `getScheduleKey()` та `@JsonIgnoreProperties(ignoreUnknown = true)`.
2. **Збереження списку кореневих об'єктів у `FileStorage.load`:** спочатку ШІ передав `mapper.readValue(file, List.class)`, через що повертався `List<LinkedHashMap>` замість `List<T>`. Замінено на типізований `mapper.getTypeFactory().constructCollectionType(List.class, type)`.