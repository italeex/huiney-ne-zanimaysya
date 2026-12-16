# SDD ledger — plan: vault/Планы/2026-12-16-huiney-mvp.md

Ruling: работаем прямо в `main`, без worktree — пользователь явно просил «пушь все туда»; цена ошибки — грязная история, лечится revert.
Ruling: глобальный `~/.gradle/gradle.properties` получил systemProp-прокси 127.0.0.1:12334 — без этого Gradle не видит сеть (в env есть HTTP(S)_PROXY); цена — настройка переживёт проект.
Task 1: complete (assembleDebug → BUILD SUCCESSFUL, apk есть)
Task 2: complete (testDebugUnitTest → 7/7 PASS)
Task 2: Ruling: тест плана «inactive at 17:59» неверен — окно 09:00–18:00 включает 17:59, конец эксклюзивный; тест заменён на 18:00.
Task 3: complete (testDebugUnitTest → 18/18 PASS)
Task 4: complete (connectedDebugAndroidTest DatabaseTest → 4/4 PASS)
Task 4: Ruling: DAO отдают сущности, сборка доменных `Rule`/`ManualSession` — методом @Transaction в DAO (проще, чем мапперы на каждую таблицу).
