# SDD ledger — plan: vault/Планы/2026-12-16-huiney-mvp.md

Ruling: работаем прямо в `main`, без worktree — пользователь явно просил «пушь все туда»; цена ошибки — грязная история, лечится revert.
Ruling: глобальный `~/.gradle/gradle.properties` получил systemProp-прокси 127.0.0.1:12334 — без этого Gradle не видит сеть (в env есть HTTP(S)_PROXY); цена — настройка переживёт проект.
Task 1: complete (assembleDebug → BUILD SUCCESSFUL, apk есть)
Task 2: complete (testDebugUnitTest → 7/7 PASS)
Task 2: Ruling: тест плана «inactive at 17:59» неверен — окно 09:00–18:00 включает 17:59, конец эксклюзивный; тест заменён на 18:00.
Task 3: complete (testDebugUnitTest → 18/18 PASS)
Task 4: complete (connectedDebugAndroidTest DatabaseTest → 4/4 PASS)
Task 4: Ruling: DAO отдают сущности, сборка доменных `Rule`/`ManualSession` — методом @Transaction в DAO (проще, чем мапперы на каждую таблицу).
Task 5: complete (testDebugUnitTest SettingsMapping → 2/2 PASS)
Task 6: complete (DeviceOwnerSuspendTest → PASS на эмуляторе с DO; suspend и unsuspend Chrome подтверждены)
Task 6: Ruling: добавлен `QUERY_ALL_PACKAGES` раньше плана — без него package visibility скрывает Chrome и тест ложно скипался.
Task 7: complete (CountdownTest 3/3 PASS; BlockScreenTest 2/2 PASS на эмуляторе)
Task 7: Ruling: экран блокировки сделан скроллируемым — на экране эмулятора кнопки уходили за границу.
Task 8: complete (ShouldOfferUnlockTest 5/5 PASS; listener/notifier/receiver собираются)
Task 9: complete (PlanCalculatorTest 2/2 PASS на эмуляторе; assembleDebug SUCCESS; watchdog, alarm, boot собраны)
Task 9: Ruling: `PlanCalculator` получил фасад `startSession`/`grant` для тестов; `PlanRepository` не заводили.
Task 10: complete (HomeScreenTest 2/2 PASS; тема, NavHost, главная, MainActivity)
Task 11: complete (TargetsScreenTest 2/2 PASS; InstalledAppsProvider, normalizeHost)
Task 12: complete (RuleValidationTest 6/6 PASS JVM; RulesScreenTest 2/2 PASS; валидация, список, редактор)
Task 13: complete (NotesScreenTest 2/2 PASS; записки и журнал)
Task 14: complete (OnboardingScreenTest 2/2 PASS; настройки, онбординг, снятие DO)
Task 10-14: Ruling: один коммит на UI-задачи — NavHost ссылается на все экраны сразу, пофайловые коммиты не собирались бы.
Task 8: Ruling: отказ в разблокировке по уведомлению показывает своё уведомление с причиной (кулдаун/лимит); Accessibility пишет BLOCKED_OPEN в журнал.
Task 15: complete (install-emulator.ps1 PASS; app запущен, онбординг рендерится, WatchdogService жив; WatchdogE2ETest + все 20 instrumented PASS)
Task 15: Ruling: .ps1 с кириллицей сохранены в UTF-8 BOM — PowerShell 5.1 без BOM ломает парсинг.
Task 15: Ruling: MainActivity стартует WatchdogService и просит POST_NOTIFICATIONS — иначе watchdog не жил до ребута.
Task 16: complete (install-device.ps1, vault/Установка на телефон.md, Home/Журнал обновлены)
Review (self, subagent упёрся в лимит): исправлено 4 Important:
- DeviceOwnerEnforcer: Chrome URLBlocklist через ArrayList (не String[]), отдельный runCatching на операцию, трекинг suspend-нутых пакетов в SharedPreferences (переживает рестарт процесса).
- UnlockRepository.changes (SharedFlow) + WatchdogService мержит его — грант применяется сразу, а не на следующей границе.
- RuleRepository.save: deleteRefs перед вставкой — снятые цели правила больше не остаются.
- BlockActivity: кнопка «5 минут» даёт глобальный грант (scopePackage=null), отказ показывает Toast (кулдаун/лимит), после гранта пинок WatchdogService.
Проверка после фиксов: 43 JVM + 20 instrumented PASS.
