<p align="center">
  <img src="assets/readme-banner.png" alt="FasdGram — клиент Telegram для Android 7.0 и новее" width="100%">
</p>

<p align="center">
  <a href="https://t.me/fasdgram">Канал в Telegram</a> ·
  <a href="#сборка">Сборка</a> ·
  <a href="#авторы">Авторы</a>
</p>

# FasdGram

Сторонний клиент Telegram для Android на базе exteraGram. В FasdGram можно настроить оформление, включить встроенные плагины в версии Full и выбрать, где обрабатывать данные для ИИ-функций.

- **Работа с сообщениями.** Локальная расшифровка голосовых сообщений и разбор переписки через выбранный ИИ-сервис.
- **Уведомления.** Если Firebase недоступен, клиент может проверять новые сообщения в фоне через резервный сервис.

## Сборка

Для сборки нужны Gradle 9.4.1, JDK 17+, Android SDK 37, NDK 29.0.14206865 и CMake 4+. Для версии Full также нужен Python 3.11.

1. Скопируйте [`API_KEYS.example`](API_KEYS.example) в `API_KEYS` и заполните поля своим Telegram API ID, API hash и параметрами подписи.
2. Поместите свой ключ подписи в `TMessagesProj/config/FasdGram.jks`.
3. Укажите путь к Python 3.11 в `local.properties` через параметр `python.build`. Для доставки уведомлений через Firebase добавьте конфигурацию своего проекта для пакета `com.fasdeq.fasdgram` в `TMessagesProj/google-services.json`.
4. Соберите APK для ARM64.

   ```sh
   gradle :TMessagesProj:assembleFullArm64Release
   ```

Готовый APK находится в `TMessagesProj/build/outputs/apk/`. Для версии Lite используйте задачу `assembleLiteArm64Release`. В Lite нет Python-движка плагинов.

## Авторы

| Проект или компонент | Авторы |
| --- | --- |
| **FasdGram** | [Fasdeq13](https://github.com/Fasdeq13) |
| **exteraGram и SDK плагинов** | [exteraSquad и участники exteraGram](https://github.com/exteraSquad/exteraGram/graphs/contributors) |
| **Telegram для Android** | [Николай Кудашов (DrKLO), команда Telegram и участники проекта](https://github.com/DrKLO/Telegram/graphs/contributors) |
| **Material Expressive** | [@itskotovski](https://t.me/itskotovski), [@yzewe](https://t.me/yzewe) |
| **AyuMoments**, на базе **re:extera v2** | [@shiawasez](https://t.me/shiawasez), [@shikaatuxplugins](https://t.me/shikaatuxplugins). А так же [@bleizixPlugins](https://t.me/bleizixPlugins). |

## Лицензия

Основной код распространяется по [GNU GPL v3 или более поздней версии](LICENSE). Атрибуция и дополнительные условия для кода exteraGram описаны в [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md). Условия сторонних компонентов приведены в их исходных файлах и каталогах.
