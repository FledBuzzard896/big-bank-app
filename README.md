# BigBank — банковское Android-приложение

Учебный проект по теме «Финансовые и банковские системы»: локальное банковское приложение на Kotlin с Jetpack Compose, шифрованной базой данных SQLCipher, QR-оплатой, кредитами, вкладами, бюджетами, аналитикой и локальными уведомлениями.

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLCipher-FF6F00)

---

## Возможности

- **Авторизация и регистрация** — вход по email/паролю, сброс пароля, поле телефона при регистрации, приветственный бонус 10 000 ₽ на первый счёт.
- **Главный дашборд** — общий баланс, код счёта, общий долг по кредитам, быстрые действия, пополнение счёта и последние операции.
- **Переводы** — по номеру телефона или карты с масками ввода, поддержкой вставки номера и проверкой баланса.
- **Оплата услуг** — ЖКХ, электроэнергия, связь, налоги, штрафы, продукты, транспорт и развлечения; сохранение и удаление шаблонов.
- **QR-оплата** — сканирование QR через CameraX + ML Kit и генерация собственного QR через ZXing.
- **Вклады** — открытие вклада под 20.3% годовых, расчёт дохода, проверка на положительную сумму и превышение баланса, досрочное закрытие без процентов и закрытие в срок с процентами.
- **Кредиты** — выдача под 19.9% годовых, лимит до 15 000 000 ₽, аннуитетный платёж, разбиение платежа на проценты и тело долга, пеня за просрочку 0.1% в день, отображение дней просрочки, защита от двойного списания (Mutex + кулдаун + блокировка кнопки), досрочное и полное погашение.
- **Пополнение счёта** — произвольная сумма, быстрые пресеты 500 / 1000 / 5000 ₽, лимит до 100 000 000 ₽, только положительные значения.
- **История операций** — сортировка по дате и сумме, детальная карточка транзакции.
- **Бюджеты** — лимиты по категориям, прогресс-бар, предупреждение о превышении.
- **Аналитика** — кольцевая диаграмма расходов по категориям с фиксированной палитрой для известных категорий и резервной палитрой для остальных.
- **Уведомления** — локальные push-уведомления в системной шторке и история в Room; без интернета и Firebase.
- **Настройки** — переключение тёмной/светлой темы, мемная картинка со звуком и выход из аккаунта.

---

## Стек технологий

| Компонент | Технология |
|---|---|
| Язык | Kotlin 2.2.10 |
| UI | Jetpack Compose, Material 3 |
| Архитектура | MVVM, Repository, Coroutines, Flow / StateFlow |
| Навигация | Navigation Compose |
| БД | Room 2.7.1 + SQLCipher 4.9.0 |
| Безопасность | EncryptedSharedPreferences, SHA-256, Certificate Pinning (OkHttp 4.12.0), RESTRICTED_TLS |
| Настройки | DataStore Preferences |
| QR | CameraX 1.4.2, ML Kit Barcode Scanning 17.3.0, ZXing Core 3.5.4 |
| Графики | MPAndroidChart 3.1.0 + кастомный Canvas |
| Уведомления | NotificationChannel, NotificationManagerCompat |
| Разрешения | Accompanist Permissions 0.36.0 |
| Тесты | JUnit 4.13.2 |

---

## Архитектура и структура проекта

```
com.example.bigbank/
├── data/
│   ├── database/
│   │   ├── dao/          # 8 DAO
│   │   ├── entities/     # 8 сущностей
│   │   └── AppDatabase.kt
│   ├── network/          # SecureNetworkClient
│   ├── repository/       # AuthRepository, BankRepository
│   └── ServiceProvider.kt
├── ui/
│   ├── analytics/
│   ├── auth/
│   ├── budget/
│   ├── dashboard/
│   ├── deposit/
│   ├── history/
│   ├── loan/
│   ├── notifications/
│   ├── payment/
│   ├── qr/
│   ├── settings/
│   ├── theme/
│   └── transfer/
├── utils/
└── MainActivity.kt
```

### База данных

Версия схемы: **8**. Ключ шифрования генерируется случайно (32 байта) и хранится в `EncryptedSharedPreferences`.

Миграции:
- `5 → 6`: добавлено поле `accountNumber` в `accounts`.
- `6 → 7`: создана таблица `notifications`.
- `7 → 8`: добавлено поле `phone` в `users`.

Сущности:
- `User` — пользователь (email, имя, телефон);
- `Account` — счёт (баланс в копейках, номер счёта);
- `Transaction` — операция;
- `Template` — шаблон платежа;
- `BudgetCategory` — лимит по категории;
- `Deposit` — вклад;
- `Loan` — кредит;
- `AppNotification` — уведомление.

---

## Безопасность

- **Шифрование БД**: SQLCipher (`SupportOpenHelperFactory`) с ключом из `EncryptedSharedPreferences` (`AES256_GCM` / `MasterKey`).
- **Пароли**: хранятся в виде SHA-256 хэша.
- **Сеть**: `OkHttpClient` с `CertificatePinner` и `ConnectionSpec.RESTRICTED_TLS` — только современный HTTPS/TLS.
- **Сессия**: `SessionManager` на базе `EncryptedSharedPreferences`.

---

## Формат QR-кода

Приложение использует собственный URI-формат для оплаты услуг:

```text
bigbank://pay?service=<название_услуги>&details=<реквизиты>&amount=<сумма>
```

Пример:

```text
bigbank://pay?service=ЖКХ%20(Квартплата)&details=1234567890&amount=1500
```

При сканировании приложение находит услугу в `ServicesList.providers`, подставляет реквизиты и сумму.

---

## Сборка и запуск

### Требования

- Android Studio с поддержкой AGP 9.x
- JDK 17
- Android SDK Platform 37 (или измени `compileSdk`/`targetSdk` в `app/build.gradle.kts`)
- Минимальная версия устройства: Android 7.0 (API 24)

### Запуск из исходников

```bash
git clone https://github.com/FledBuzzard896/big-bank-app.git
cd big-bank-app
```

1. Открой проект в Android Studio.
2. Дождись синхронизации Gradle.
3. Запусти конфигурацию `app` на эмуляторе или устройстве.

### Сборка релизного APK

Через Android Studio:

`Build → Generate Signed Bundle / APK → APK → release`

Или через терминал:

```bash
./gradlew assembleRelease
```

Готовый файл: `app/build/outputs/apk/release/app-release.apk`.

---

## Релизы

Все версии доступны в разделе **Releases**:

- [Все релизы](https://github.com/FledBuzzard896/big-bank-app/releases)
- [BigBank v1.1.0 (последний)](https://github.com/FledBuzzard896/big-bank-app/releases/tag/v1.1.0)
- [BigBank v1.0.0](https://github.com/FledBuzzard896/big-bank-app/releases/tag/v1.0.0)

---

## Примечание

Приложение полностью локальное и не требует внешнего сервера или Firebase. Уведомления генерируются локально при банковских операциях. Сетевой модуль с Certificate Pinning подготовлен для будущих HTTPS-запросов.
