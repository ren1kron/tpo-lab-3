# Тестовое покрытие XTool.ru

Дата формирования: 19.04.2026.

| Прецедент | Автотест JUnit | Selenium IDE шаблон | Основные проверки | Браузеры |
|---|---|---|---|---|
| UC-01 Главная страница | `homePageDisplaysMainPublicAreas` | `UC-01 Главная страница` | Главный заголовок, меню, регистрация, вход, блок "Траст сайта", footer | Chrome, Firefox |
| UC-02 Навигация по SEO-разделам | `seoNavigationLinksOpenPublicSections` | `UC-02 Навигация` | Переходы в `/analyze/`, `/backlinks/`, `/analyze/poseshchaemost-sajta/`, `/analyze/yandex-iks/` | Chrome, Firefox |
| UC-03 Форма проверки сайта | `siteAnalysisFormShowsCaptchaBoundary` | `UC-03 Captcha boundary` | Ввод `xtool.ru`, нажатие "Проверить", наличие "Решите пример" | Chrome, Firefox |
| UC-04 Страница анализа | `analyzePageShowsMassCheckRestriction` | `UC-04 Анализ сайта` | Форма анализа, textarea массовой проверки, ограничение для неавторизованных | Chrome, Firefox |
| UC-05 Авторизация | `loginModalAllowsOnlyNegativePublicCheck` | `UC-05 Авторизация UI` | Модальное окно, поля email/пароль, негативный вход без авторизации | Chrome, Firefox |
| UC-06 Регистрация | `registrationPageValidatesEmailAndConsent` | `UC-06 Регистрация` | Email, чекбокс правил, негативная отправка некорректного email | Chrome, Firefox |
| UC-07 Восстановление доступа | `passwordRestorePageValidatesEmail` | `UC-07 Восстановление` | Email, кнопка восстановления, негативная отправка некорректного email | Chrome, Firefox |
| UC-08 MD5 | `md5ToolEncodesText` | `UC-08 MD5` | `test` -> `098f6bcd4621d373cade4e832627b4f6` | Chrome, Firefox |
| UC-09 Base64 | `base64ToolEncodesAndDecodesText` | `UC-09 Base64` | `Привет` -> `0J/RgNC40LLQtdGC` -> `Привет` | Chrome, Firefox |
| UC-10 JSON | `jsonToolsEncodeAndDecodeText` | `UC-10 JSON` | JSON Encode с кириллицей, JSON Decode для `{"name":"Иван","age":30}` | Chrome, Firefox |
| UC-11 Успешная авторизация | `loginWithRealAccount` | Credentials-only JUnit scenario | Вход с реальными `xtool.auth.login/password`, исчезновение публичной кнопки входа, появление auth UI | Chrome, Firefox |

## Правила локаторов

- В Java-тестах используется только `By.xpath(...)`.
- В Selenium IDE targets для элементных команд начинаются с `xpath=`.
- Локаторы не используют выбор по `id`; применяются текст, `href`, `placeholder`, `type`, `value`, `action`, `name`, `data-type` и положение внутри формы.

## Команды запуска

```bash
java -jar selenium-server-4.43.0.jar standalone --port 4444
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=chrome,firefox
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=chrome
./gradlew test -Dselenium.remoteUrl=http://localhost:4444 -Dxtool.browsers=firefox
```

Если `-Dselenium.remoteUrl` не передан, Selenium-тесты отключаются на уровне JUnit condition. Это позволяет выполнять обычную проверку компиляции проекта без запущенного Selenium Server.

Тест успешной авторизации запускается только при переданных credentials:

```bash
./gradlew cleanTest test \
  -Dselenium.remoteUrl=http://localhost:4444 \
  -Dxtool.browsers=chrome,firefox \
  -Dxtool.auth.login="your-login" \
  -Dxtool.auth.password="your-password"
```
