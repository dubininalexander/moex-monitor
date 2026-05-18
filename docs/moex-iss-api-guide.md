# MOEX ISS API: как использовать открытое API Московской биржи

Документ подготовлен на основе живых запросов к `https://iss.moex.com/iss/` и ориентирован на сценарий приложения `MOEX Monitor`.

Проверено: `2026-05-18`.

---

## 1. Что это за API

`MOEX ISS API` — открытый HTTP API Московской биржи для получения:
- справочной информации по инструментам;
- списка бумаг;
- текущих рыночных данных;
- исторических данных;
- дополнительных данных по облигациям, включая доходность.

Для базового использования авторизация не требуется.

Базовый URL:

```text
https://iss.moex.com/iss/
```

Для Android-приложения удобнее всего использовать формат `JSON`.

---

## 2. Главный вывод для проекта MOEX Monitor

Если пользователь вводит **ISIN**, то в приложении **не стоит строить всю логику только на ISIN**.

Практический рабочий сценарий такой:

1. пользователь вводит `ISIN`;
2. приложение делает поиск через `search endpoint`;
3. из результата получает:
   - `SECID`;
   - `primary_boardid` или `marketprice_boardid`;
   - тип бумаги (`group` / `type`);
4. приложение сохраняет у себя не только `ISIN`, но и:
   - `SECID`;
   - `BOARDID`;
   - `market` (`shares` или `bonds`);
5. все дальнейшие запросы на котировки и историю делает уже по `SECID + BOARDID + market`.

Это ключевой момент. Прямой путь вида `.../securities/{ISIN}` работает нестабильно или вообще не работает как ожидается. На практике основной идентификатор в маршрутах — именно `SECID`.

---

## 3. Ключевые сущности в ISS API

### 3.1 SECID
Биржевой идентификатор инструмента.

Примеры:
- `SBER` — акция Сбербанка;
- `SU26238RMFS4` — облигация ОФЗ.

### 3.2 ISIN
Международный идентификатор бумаги.

Примеры:
- `RU0009029540` — акция Сбербанка;
- `RU000A1038V6` — ОФЗ 26238.

### 3.3 Engine
Верхний уровень рынка. Для акций и облигаций в вашем проекте нужен:

```text
engine = stock
```

### 3.4 Market
Подрынок внутри engine.

Для проекта нужны в первую очередь:
- `shares`
- `bonds`

### 3.5 Board
Режим торгов / торговая доска.

Примеры:
- `TQBR` — основной режим акций;
- `TQOB` — основной режим для части облигаций.

Именно `BOARDID` часто нужен для корректного запроса market data.

---

## 4. Формат ответов ISS API

Очень важная особенность: API часто возвращает данные в табличном формате:

```json
{
  "marketdata": {
    "columns": ["SECID", "LAST", "OPEN", "LOW", "HIGH"],
    "data": [
      ["SBER", 321.81, 323.25, 321.31, 324.10]
    ]
  }
}
```

То есть данные приходят не как обычные JSON-объекты, а как:
- `columns` — список имён полей;
- `data` — массив строк значений.

### Практическая рекомендация
Сразу заложите отдельный mapper/helper, который умеет превращать:

```text
columns + row[] -> Map<String, Any?>
```

или сразу в typed model.

Без этого с API будет неудобно работать.

---

## 5. Полезные параметры запроса

### 5.1 `iss.meta=off`
Отключает лишние метаданные и уменьшает размер ответа.

Рекомендуется использовать почти везде.

Пример:

```text
?iss.meta=off
```

### 5.2 `iss.only=`
Позволяет запросить только нужные блоки ответа.

Примеры:
- `iss.only=boards`
- `iss.only=marketdata`
- `iss.only=securities,marketdata`
- `iss.only=securities,marketdata,marketdata_yields`

Это полезно для ускорения работы приложения.

---

## 6. Базовый рабочий сценарий для вашего приложения

## 6.1 Шаг 1. Найти бумагу по ISIN

Рабочий endpoint:

```text
GET /iss/securities.json?q={ISIN}&iss.meta=off
```

Пример:

```text
https://iss.moex.com/iss/securities.json?q=RU0009029540&iss.meta=off
```

Что реально приходит в ответе:
- `secid`
- `shortname`
- `name`
- `isin`
- `is_traded`
- `type`
- `group`
- `primary_boardid`
- `marketprice_boardid`

### Что важно
Поиск по `q=` может вернуть **несколько строк** на один и тот же `ISIN`.

Например, для `RU0009029540` возвращаются несколько записей, но для приложения нужна актуальная торгуемая бумага.

### Как выбирать нужную запись
Рекомендуемый фильтр:
1. `isin == введённый ISIN`
2. `is_traded == 1`
3. `group` входит в нужные категории:
   - `stock_shares`
   - `stock_bonds`
4. есть `primary_boardid` или `marketprice_boardid`

### Как определить тип бумаги
По полю `group`:
- `stock_shares` -> акция
- `stock_bonds` -> облигация

Дополнительно можно смотреть `type`, например:
- `common_share`
- `ofz_bond`

### Что сохранять после поиска
Минимальный набор для локальной БД:
- `isin`
- `secid`
- `name`
- `shortname`
- `group`
- `type`
- `boardId = marketprice_boardid ?: primary_boardid`
- `market = shares | bonds`

---

## 6.2 Шаг 2. При необходимости получить список досок для бумаги

Endpoint:

```text
GET /iss/securities/{SECID}.json?iss.only=boards&iss.meta=off
```

Пример:

```text
https://iss.moex.com/iss/securities/SBER.json?iss.only=boards&iss.meta=off
```

Этот запрос возвращает список доступных `boardid` и флаг `is_primary`.

### Когда это нужно
- если search endpoint не дал надёжный `boardId`;
- если нужно выбрать основную доску;
- если нужно отобразить техническую информацию по инструменту.

### На что смотреть
- `boardid`
- `is_primary`
- `is_traded`
- `market`
- `engine`

---

## 6.3 Шаг 3. Получить текущие данные по акции

Для акций лучше использовать board-specific endpoint:

```text
GET /iss/engines/stock/markets/shares/boards/{BOARDID}/securities/{SECID}.json?iss.meta=off
```

Пример:

```text
https://iss.moex.com/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.meta=off
```

В ответе обычно есть блоки:
- `securities`
- `marketdata`

### Полезные поля для приложения
Из `securities`:
- `SECID`
- `BOARDID`
- `SHORTNAME`
- `SECNAME`
- `ISIN`
- `PREVPRICE`
- `PREVWAPRICE`
- `CURRENCYID`
- `SECTYPE`
- `LISTLEVEL`

Из `marketdata`:
- `OPEN`
- `LOW`
- `HIGH`
- `LAST`
- `LASTCHANGE`
- `LASTCHANGEPRCNT`
- `NUMTRADES`
- `VOLTODAY`
- `VALTODAY`
- `UPDATETIME`
- `TIME`
- `SYSTIME`
- `TRADINGSTATUS`

### Что брать как текущую цену
Рекомендуемый приоритет:
1. `LAST`
2. `MARKETPRICE2`
3. `LCURRENTPRICE`
4. `PREVPRICE` как fallback

Причина: в некоторые моменты часть полей может быть `null`.

---

## 6.4 Шаг 4. Получить текущие данные по облигации

Для облигаций аналогичный маршрут:

```text
GET /iss/engines/stock/markets/bonds/boards/{BOARDID}/securities/{SECID}.json?iss.meta=off
```

Пример:

```text
https://iss.moex.com/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26238RMFS4.json?iss.meta=off
```

Для облигаций в ответе могут быть блоки:
- `securities`
- `marketdata`
- `marketdata_yields`
- `dataversion`

### Дополнительные полезные поля для облигаций
Из `securities`:
- `COUPONVALUE`
- `NEXTCOUPON`
- `ACCRUEDINT`
- `MATDATE`
- `YIELDATPREVWAPRICE`
- `COUPONPERCENT`
- `BONDTYPE`
- `BONDSUBTYPE`

Из `marketdata`:
- `OPEN`
- `LOW`
- `HIGH`
- `LAST`
- `LASTCHANGEPRCNT`
- `YIELD`
- `WAPRICE`
- `VOLTODAY`
- `VALTODAY`
- `SYSTIME`

Из `marketdata_yields`:
- `PRICE`
- `EFFECTIVEYIELD`
- `DURATION`
- `WAPRICE`
- `YIELDDATE`
- `TRADEMOMENT`
- `SYSTIME`

### Что особенно полезно для UI облигации
- текущая цена;
- доходность;
- купон;
- дата следующего купона;
- дата погашения;
- НКД (`ACCRUEDINT`).

---

## 6.5 Шаг 5. Получить историю торгов

Endpoint для истории:

```text
GET /iss/history/engines/stock/markets/{MARKET}/boards/{BOARDID}/securities/{SECID}.json?from={DATE}&till={DATE}&iss.meta=off
```

Пример для акции:

```text
https://iss.moex.com/iss/history/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?from=2026-05-12&till=2026-05-18&iss.meta=off
```

В ответе есть блок `history`.

### Полезные поля
- `TRADEDATE`
- `OPEN`
- `LOW`
- `HIGH`
- `CLOSE`
- `WAPRICE`
- `VOLUME`
- `VALUE`
- `NUMTRADES`

Это удобно для:
- экрана деталей;
- мини-графика;
- вычисления тренда за период.

---

## 6.6 Шаг 6. Получить свечи для графика

Если позже в приложении появится график, можно использовать candles endpoint.

Пример:

```text
https://iss.moex.com/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER/candles.json?from=2026-05-12&till=2026-05-18&interval=24&iss.meta=off
```

Возвращается блок `candles` с полями:
- `open`
- `close`
- `high`
- `low`
- `value`
- `volume`
- `begin`
- `end`

Это удобнее для графика, чем обычный `history`.

---

## 7. Какие эндпоинты реально нужны вашему приложению

Для `MOEX Monitor` достаточно начать с этих запросов.

### 7.1 Поиск бумаги по ISIN

```text
GET /iss/securities.json?q={ISIN}&iss.meta=off
```

### 7.2 Уточнение досок по SECID

```text
GET /iss/securities/{SECID}.json?iss.only=boards&iss.meta=off
```

### 7.3 Текущие данные по акции

```text
GET /iss/engines/stock/markets/shares/boards/{BOARDID}/securities/{SECID}.json?iss.only=securities,marketdata&iss.meta=off
```

### 7.4 Текущие данные по облигации

```text
GET /iss/engines/stock/markets/bonds/boards/{BOARDID}/securities/{SECID}.json?iss.only=securities,marketdata,marketdata_yields&iss.meta=off
```

### 7.5 История по бумаге

```text
GET /iss/history/engines/stock/markets/{MARKET}/boards/{BOARDID}/securities/{SECID}.json?from={DATE}&till={DATE}&iss.meta=off
```

### 7.6 Свечи для графика

```text
GET /iss/engines/stock/markets/{MARKET}/boards/{BOARDID}/securities/{SECID}/candles.json?from={DATE}&till={DATE}&interval=24&iss.meta=off
```

---

## 8. Рекомендуемый data flow для Android-приложения

## 8.1 Добавление бумаги пользователем

1. Пользователь вводит `ISIN`.
2. Приложение вызывает:

```text
/iss/securities.json?q={ISIN}
```

3. Из результатов выбирается лучшая запись.
4. В БД сохраняются:
   - `isin`
   - `secid`
   - `boardId`
   - `market`
   - `type`
   - `name`
   - `shortname`
5. Сразу после этого выполняется первый запрос на market data.

## 8.2 Регулярное обновление каждые 10 секунд

Для каждой сохранённой бумаги:
1. берем `market`, `boardId`, `secid`;
2. вызываем board-specific endpoint;
3. обновляем локальный snapshot цены;
4. UI читает данные из Room.

### Почему так лучше
- UI не зависит от сети напрямую;
- проще кэшировать;
- проще переживать офлайн-режим;
- проще показывать `last updated`.

---

## 9. Поля API и как маппить их в ваш UI

Ниже — практическое сопоставление для основного списка.

| Поле UI | Откуда брать | Комментарий |
|---|---|---|
| ISIN | `securities.ISIN` или search result `isin` | хранить в БД |
| Название | `securities.SHORTNAME` / `securities.SECNAME` | для списка лучше `SHORTNAME` |
| Тип | search result `group` / `type` | `stock_shares` / `stock_bonds` |
| Текущая цена | `marketdata.LAST` | нужен fallback |
| Цена открытия | `marketdata.OPEN` | |
| Минимум | `marketdata.LOW` | |
| Максимум | `marketdata.HIGH` | |
| Изменение за день, % | `marketdata.LASTCHANGEPRCNT` | |
| Объём | `marketdata.VOLTODAY` | для облигаций дополнительно можно смотреть `VALUE` |
| Время обновления | `marketdata.SYSTIME` или `UPDATETIME` | `SYSTIME` обычно надёжнее |
| Доходность облигации | `marketdata_yields.EFFECTIVEYIELD` | только для bond |
| Следующий купон | `securities.NEXTCOUPON` | только для bond |
| НКД | `securities.ACCRUEDINT` | только для bond |
| Погашение | `securities.MATDATE` | только для bond |

### Важное замечание
Не рассчитывайте, что все поля всегда заполнены. В MOEX ISS часть значений может быть `null`.

---

## 10. Что хранить в локальной БД

Для вашего кейса желательно хранить не только пользовательский `ISIN`, но и технические ключи API.

### Таблица инструмента
Рекомендуемые поля:
- `isin`
- `secid`
- `boardId`
- `market`
- `group`
- `type`
- `shortName`
- `fullName`
- `currency`
- `addedAt`

### Таблица текущего snapshot
Рекомендуемые поля:
- `securityId`
- `lastPrice`
- `openPrice`
- `lowPrice`
- `highPrice`
- `changePercent`
- `volume`
- `updatedAt`
- `rawTradingStatus`

### Таблица анализа GigaChat
- `securityId`
- `analysisText`
- `createdAt`
- `sourceSnapshotTime`

---

## 11. Практические особенности и подводные камни

## 11.1 Не использовать ISIN как единственный runtime key
`ISIN` удобен для ввода пользователем, но для запросов в ISS API основной рабочий ключ — `SECID`.

## 11.2 Один ISIN может дать несколько результатов
Поэтому обязательно фильтруйте поисковую выдачу.

## 11.3 Нужна привязка к board
Один и тот же инструмент может иметь несколько `boardid`. Для актуальной цены лучше использовать `marketprice_boardid` или `primary_boardid`.

## 11.4 Формат ответа табличный
Нужен универсальный parser.

## 11.5 Некоторые значения могут быть `null`
Особенно вне основной торговой сессии или при низкой ликвидности.

## 11.6 Для облигаций полезен отдельный блок `marketdata_yields`
Если нужен хороший экран облигации, его стоит учитывать сразу.

## 11.7 Частота запросов
Публично доступной жёсткой спецификации лимитов в проверенных ответах не найдено, поэтому лучше работать консервативно:
- polling только для сохранённых бумаг;
- ограничивать количество параллельных запросов;
- использовать retry/backoff;
- не дёргать API агрессивно при ошибках.

---

## 12. Рекомендуемая стратегия обновления для вашего проекта

У вас в ТЗ указано автообновление раз в `10 секунд`.

Это возможно, но с ограничениями.

### Безопасная стратегия
- обновлять только когда приложение активно;
- не запускать второе обновление, пока первое не завершилось;
- ограничить параллелизм;
- сохранять в БД только последнее состояние для списка;
- историю подгружать отдельно по запросу на detail screen.

### Почему это важно
Если пользователь сохранит 50 бумаг, 50 отдельных запросов каждые 10 секунд могут стать тяжёлыми как для клиента, так и для API.

---

## 13. Минимальный набор запросов для MVP

Если делать только самое нужное, для MVP достаточно следующего:

### Добавление бумаги
1. `GET /iss/securities.json?q={ISIN}`

### Получение текущих котировок
2. `GET /iss/engines/stock/markets/shares/boards/{BOARDID}/securities/{SECID}.json`
3. `GET /iss/engines/stock/markets/bonds/boards/{BOARDID}/securities/{SECID}.json`

### Получение истории для detail screen
4. `GET /iss/history/engines/stock/markets/{MARKET}/boards/{BOARDID}/securities/{SECID}.json`

Для графиков позже можно добавить:
5. `GET /candles.json`

---

## 14. Готовый алгоритм для реализации в проекте

## 14.1 Добавление новой бумаги
- проверить локально формат `ISIN`;
- выполнить поиск через `/iss/securities.json?q=`;
- отфильтровать результаты;
- выбрать лучшую запись;
- вычислить `market`:
  - `stock_shares -> shares`
  - `stock_bonds -> bonds`
- сохранить `secid`, `boardId`, `market`;
- выполнить первичную загрузку market data.

## 14.2 Обновление списка
- прочитать сохранённые инструменты из Room;
- для каждого вызвать market endpoint;
- обновить snapshot;
- в UI отрисовать данные из БД.

## 14.3 Экран деталей
- взять сохранённые `market`, `boardId`, `secid`;
- запросить подробные текущие данные;
- запросить историю или candles;
- для облигации дополнительно использовать `marketdata_yields`.

## 14.4 Передача данных в GigaChat
Для запроса к GigaChat достаточно передавать нормализованный snapshot:
- название;
- тип бумаги;
- текущую цену;
- изменение за день;
- open/high/low;
- объём;
- для облигации: доходность, купон, дата погашения.

---

## 15. Что стоит исправить в исходных ожиданиях проекта

В начальном описании проекта легко предположить, что можно использовать такие маршруты:

```text
/engines/stock/markets/shares/securities/{ISIN}
/engines/stock/markets/bonds/securities/{ISIN}
```

На практике лучше считать это **не основным вариантом**.

Надёжный путь для приложения такой:

```text
ISIN -> search -> SECID + BOARDID + market -> marketdata/history
```

Именно это стоит закладывать в архитектуру приложения и БД.

---

## 16. Полезные живые примеры

### Поиск акции по ISIN
```text
https://iss.moex.com/iss/securities.json?q=RU0009029540&iss.meta=off
```

### Поиск облигации по ISIN
```text
https://iss.moex.com/iss/securities.json?q=RU000A1038V6&iss.meta=off
```

### Доски для SBER
```text
https://iss.moex.com/iss/securities/SBER.json?iss.only=boards&iss.meta=off
```

### Текущие данные по SBER
```text
https://iss.moex.com/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.only=securities,marketdata&iss.meta=off
```

### Текущие данные по ОФЗ 26238
```text
https://iss.moex.com/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26238RMFS4.json?iss.only=securities,marketdata,marketdata_yields&iss.meta=off
```

### История по SBER
```text
https://iss.moex.com/iss/history/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?from=2026-05-12&till=2026-05-18&iss.meta=off
```

### Свечи по SBER
```text
https://iss.moex.com/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER/candles.json?from=2026-05-12&till=2026-05-18&interval=24&iss.meta=off
```

---

## 17. Итог

Для вашего приложения открытый `MOEX ISS API` подходит хорошо, но использовать его лучше не напрямую по `ISIN`, а через двухшаговую схему:

```text
ISIN -> поиск -> SECID/BOARDID/market -> котировки и история
```

### Что критично заложить сразу
- хранить `SECID`, `BOARDID`, `market` в БД;
- уметь парсить `columns + data`;
- использовать `iss.meta=off`;
- использовать `iss.only=` для минимизации трафика;
- закладывать fallback на `null` значения;
- обновлять данные осторожно при polling раз в 10 секунд.

Если следовать этой схеме, API достаточно для:
- списка акций и облигаций;
- актуальных котировок;
- detail screen;
- истории;
- передачи структурированных данных в `GigaChat` для анализа.

