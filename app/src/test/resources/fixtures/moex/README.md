# MOEX ISS fixtures

These JSON files are real MOEX ISS API responses recorded on 2026-12-14.
They are used by deterministic JVM unit tests, so the default test suite does
not need network access or the Russian Trusted Root CA certificates.

| File | MOEX request |
| --- | --- |
| `securities_share_sber.json` | `/iss/securities.json?q=RU0009029540&iss.meta=off` |
| `securities_bond_ofz.json` | `/iss/securities.json?q=RU000A108EH4&iss.meta=off` |
| `securities_bond_corporate.json` | `/iss/securities.json?q=RU000A10DS74&iss.meta=off` |
| `current_share_sber.json` | `/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER.json?iss.meta=off` |
| `current_bond_ofz.json` | `/iss/engines/stock/markets/bonds/boards/TQOB/securities/SU26248RMFS3.json?iss.meta=off` |
| `current_bond_corporate.json` | `/iss/engines/stock/markets/bonds/boards/TQCB/securities/RU000A10DS74.json?iss.meta=off` |
| `candles_share_sber.json` | `/iss/engines/stock/markets/shares/boards/TQBR/securities/SBER/candles.json?from=2026-05-12&till=2026-05-18&interval=24&iss.meta=off` |

Deterministic tests live in the `com.moexmonitor.app.local` package; live
tests live in `com.moexmonitor.app.live` and call the real API:

```bash
# local tests only
./gradlew :app:testDebugUnitTest --tests "com.moexmonitor.app.local.*"

# live tests only
./gradlew :app:liveTest --tests "com.moexmonitor.app.live.*"
```
