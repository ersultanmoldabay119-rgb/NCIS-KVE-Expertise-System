# Раздел 6. Требования к данным и документам

## 1. Реализованные принципы хранения и обработки данных

1. **Структурированные метаданные + бинарные вложения:** для каждой загрузки фиксируются идентификатор документа, проект, организация (тенант), раздел, автор, дата/время загрузки (`Instant`), номер версии, имя файла, формат, размер в байтах и контрольная сумма **SHA-256**.
2. **Неизменяемость оригиналов:** `DocumentVersion` выполняет защитное копирование байтового массива как при сохранении, так и при чтении (`readOriginalContentCopy()`), гарантируя, что просмотр никогда не изменяет исходный файл.
3. **Проверка целостности:** метод `verifyIntegrity()` пересчитывает SHA-256 оригинала и сверяет его с зафиксированной контрольной суммой.
4. **Классификация данных (`DataClassification`):**
   - `PUBLIC` — Общедоступные;
   - `INTERNAL` — Внутренние;
   - `CONFIDENTIAL` — Конфиденциальные;
   - `PERSONAL` — Персональные данные;
   - `EXPERT_SECRET` — Экспертная тайна (ограниченный доступ организации).
5. **Политика хранения и уничтожения:** атрибут `retentionPolicy` фиксирует правило определения сроков, места хранения, архивирования и уничтожения после правовой экспертизы и согласования с нормативными требованиями РК.

## 2. Реализация на Java (ООП)

- [`src/kz/nciskve/documents/DataClassification.java`](../../src/kz/nciskve/documents/DataClassification.java)
- [`src/kz/nciskve/documents/DocumentVersion.java`](../../src/kz/nciskve/documents/DocumentVersion.java)
- [`src/kz/nciskve/documents/DocumentRepository.java`](../../src/kz/nciskve/documents/DocumentRepository.java)
- Тест: `testDocumentValidationImmutabilityAndAntivirus` в [`AcceptanceTestSuite.java`](../../test/kz/nciskve/AcceptanceTestSuite.java).
