## Лабораторна робота №5 (Comparable, Comparator та Stream API)

### Використання ШІ та промпт
Для проєктування спадкоємців `GenericRepository<T>`, реалізації `Comparable<T>`, багаторівневих компараторів і конвеєрів Stream API використовувався чат-асистент на базі LLM. Дослівний промпт:
> *"Implement Lab 5 for my Java Animal Shelter project: add Comparable<T> to Animal and CareSchedule consistent with equals, extend GenericRepository<T> with stream(), findAllSorted(Comparator), and findAllSortedByIdentity(SortOrder), create AnimalRepository and CareScheduleRepository using Stream API (filter, map, sorted, distinct, limit, findFirst, groupingBy, reduce/sum) with SLF4J logging, 11 JUnit 5 tests, and Main demonstration."*

### Помилки та недоліки ШІ, які довелося виправляти самостійно
1. **Неузгодженість `compareTo` з `equals` у `CareSchedule`:** у першому варіанті ШІ запропонував реалізувати `CareSchedule.compareTo` лише за датою початку `startDate`, тоді як `equals` враховує трійку `(animal, keeper, startDate)`, через що різні розклади на один день давали `compareTo == 0`. Виправлено на багатоступеневий `Comparator.comparing` за всіма трьома полями.
2. **Використання `isPresent()` + `get()` у `Main`:** у початковому коді демонстрації порожнього пошуку ШІ перевіряв `Optional` через `if (opt.isPresent()) { opt.get(); }`, що прямо суперечить вимогам завдання. Переписано на функціональний стиль із `.map(...).orElse(...)` та `.ifPresentOrElse(...)`.