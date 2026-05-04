# Отчет о функциональном тестировании XTool.ru

Дата подготовки: 19.04.2026.

## Окружение

- ОС: macOS, aarch64.
- Java: 17.
- Gradle: 9.3.1.
- Selenium Java: 4.43.0.
- Исполнение браузеров: Selenium Server `standalone` через `RemoteWebDriver`.
- Тестовый сайт: `https://xtool.ru`.
- Google Chrome: 147.0.7727.57, chromedriver 147.0.7727.57.
- Firefox Developer Edition: 149.0b4, geckodriver 0.36.0.

## Реализация

- Сценарии автоматизированы в `XtoolPublicInterfaceTest`.
- Selenium IDE-шаблон сохранен в `selenium-ide/xtool-public.side`.
- Все элементные локаторы оформлены через XPath.
- При падении JUnit/Selenium-теста сохраняются screenshot, HTML страницы и текст ошибки в `app/build/reports/selenium/`.
- Тест успешной авторизации выполняется только при переданных `xtool.auth.login` и `xtool.auth.password`; без них сценарий пропускается.

## Результаты

| Набор | Chrome | Firefox | Комментарий |
|---|---|---|---|
| UC-01 Главная страница | PASSED | PASSED | Проверены публичные блоки и навигация |
| UC-02 Навигация | PASSED | PASSED | Проверены SEO-разделы |
| UC-03 Captcha boundary | PASSED | PASSED | Captcha не решается, проверяется только ограничение |
| UC-04 Анализ сайта | PASSED | PASSED | Проверено ограничение массовой проверки |
| UC-05 Авторизация UI | PASSED | PASSED | Использованы фиктивные учетные данные |
| UC-06 Регистрация | PASSED | PASSED | Реальная учетная запись не создавалась |
| UC-07 Восстановление | PASSED | PASSED | Реальная заявка не создавалась |
| UC-08 MD5 | PASSED | PASSED | Проверен ожидаемый MD5-хеш |
| UC-09 Base64 | PASSED | PASSED | Проверены кодирование и декодирование |
| UC-10 JSON | PASSED | PASSED | Проверены JSON Encode и JSON Decode |
| UC-11 Успешная авторизация | SKIPPED без credentials | SKIPPED без credentials | Для запуска нужны `xtool.auth.login` и `xtool.auth.password` |

Фактические команды проверки:

```bash
./gradlew test
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=chrome
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=firefox
```

Результат всех трех запусков: `BUILD SUCCESSFUL`.

Запуск сценария успешной авторизации:

```bash
./gradlew cleanTest test \
  -Dselenium.remoteUrl=http://localhost:4444 \
  -Dxtool.browsers=chrome,firefox \
  -Dxtool.auth.login="your-login" \
  -Dxtool.auth.password="your-password"
```

## Ограничения

- Legacy Selenium RC не используется буквально: современный запуск выполнен в RC-стиле через Selenium Server и `RemoteWebDriver`.
- Авторизованные операции, покупка баллов, создание аккаунта и массовые проверки аккаунта исключены.
- Captcha/арифметический пример не обходится автоматически.
- Точные SEO-метрики, live-списки проверок и даты апдейтов не проверяются, потому что они изменяются независимо от тестов.

## Команды

```bash
java -jar selenium-server-4.43.0.jar standalone --port 4444
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=chrome,firefox
```

На локальной машине стабильный запуск Selenium Server выполнялся с явной конфигурацией драйвера:

```bash
java -jar /tmp/selenium-server-4.43.0.jar standalone --port 4444 --detect-drivers false --disable-ui true --max-sessions 1 --driver-configuration display-name="Chrome" max-sessions=1 webdriver-path="/Users/ren1kron/.cache/selenium/chromedriver/mac-arm64/147.0.7727.57/chromedriver" stereotype='{"browserName":"chrome"}'

java -jar /tmp/selenium-server-4.43.0.jar standalone --port 4444 --detect-drivers false --disable-ui true --max-sessions 1 --driver-configuration display-name="Firefox Developer Edition" max-sessions=1 webdriver-path="/Users/ren1kron/.cache/selenium/geckodriver/mac-arm64/0.36.0/geckodriver" stereotype='{"browserName":"firefox"}'
```
