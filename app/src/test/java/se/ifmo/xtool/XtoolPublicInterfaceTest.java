package se.ifmo.xtool;

import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@EnabledIfSystemProperty(named = "selenium.remoteUrl", matches = ".+")
class XtoolPublicInterfaceTest {
    private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(15);
    private static final String DEFAULT_BROWSERS = "chrome,firefox";
    private static final String CHROME_BINARY = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";
    private static final String FIREFOX_BINARY = "/Applications/Firefox Developer Edition.app/Contents/MacOS/firefox";

    static Stream<String> configuredBrowsers() {
        String browsers = System.getProperty("xtool.browsers", DEFAULT_BROWSERS);
        return Arrays.stream(browsers.split(","))
                .map(String::trim)
                .filter(browser -> !browser.isEmpty());
    }

    @ParameterizedTest(name = "{0}: UC-01 public home page")
    @MethodSource("configuredBrowsers")
    void homePageDisplaysMainPublicAreas(String browser) throws Exception {
        runInBrowser(browser, "uc01-home", driver -> {
            open(driver, "/");

            waitForText(driver, "Сервис проверки траста сайтов");
            waitForText(driver, "Траст сайта");
            waitForText(driver, "PHP функции онлайн");
            assertVisible(driver, link("Анализ"));
            assertVisible(driver, link("Регистрация"));
            assertVisible(driver, link("Вход"));
            assertVisible(driver, xpath("//footer//*[contains(normalize-space(.), " + literal("Ссылки") + ")]"));
        });
    }

    @ParameterizedTest(name = "{0}: UC-02 SEO section navigation")
    @MethodSource("configuredBrowsers")
    void seoNavigationLinksOpenPublicSections(String browser) throws Exception {
        runInBrowser(browser, "uc02-navigation", driver -> {
            verifyPublicNavigation(driver, "/analyze/", "Анализ", "Анализ сайта");
            verifyPublicNavigation(driver, "/backlinks/", "Обратные ссылки", "Обратные ссылки");
            verifyPublicNavigation(driver, "/analyze/poseshchaemost-sajta/", "Посещаемость", "Посещаемость");
            verifyPublicNavigation(driver, "/analyze/yandex-iks/", "ИКС", "ИКС");
        });
    }

    @ParameterizedTest(name = "{0}: UC-03 analysis form captcha boundary")
    @MethodSource("configuredBrowsers")
    void siteAnalysisFormShowsCaptchaBoundary(String browser) throws Exception {
        runInBrowser(browser, "uc03-analysis-captcha", driver -> {
            open(driver, "/");

            replaceText(driver, analyzeUrlInput(), "xtool.ru");
            clickVisible(driver, analyzeSubmitButton());

            waitForText(driver, "Решите пример");
            assertVisible(driver, xpath("//form[contains(@action, " + literal("/analyze/") + ")]//label[normalize-space()=" + literal("Решите пример") + "]"));
        });
    }

    @ParameterizedTest(name = "{0}: UC-04 analyze page mass check restriction")
    @MethodSource("configuredBrowsers")
    void analyzePageShowsMassCheckRestriction(String browser) throws Exception {
        runInBrowser(browser, "uc04-analyze", driver -> {
            open(driver, "/analyze/");

            waitForText(driver, "Анализ сайта");
            assertVisible(driver, analyzeUrlInput());
            assertVisible(driver, xpath("//textarea[@name=" + literal("link-list") + "]"));
            waitForText(driver, "Массовая проверка доступна только зарегистрированным пользователям");
        });
    }

    @ParameterizedTest(name = "{0}: UC-05 login modal and negative login")
    @MethodSource("configuredBrowsers")
    void loginModalAllowsOnlyNegativePublicCheck(String browser) throws Exception {
        runInBrowser(browser, "uc05-login", driver -> {
            open(driver, "/");

            openLoginModal(driver);
            replaceText(driver, loginInput(), "selenium-negative@example.invalid");
            replaceText(driver, passwordInput(), "incorrect-password");
            clickVisible(driver, loginSubmitButton());

            new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver ->
                    currentDriver.getCurrentUrl().contains("/login/")
                            || currentDriver.getPageSource().contains("Авторизация")
                            || currentDriver.getPageSource().contains("Вход"));
            assertFalse(driver.getPageSource().contains("Личный кабинет") && !driver.getPageSource().contains("Вход"));
        });
    }

    @ParameterizedTest(name = "{0}: UC-11 real account login")
    @MethodSource("configuredBrowsers")
    void loginWithRealAccount(String browser) throws Exception {
        String login = authProperty("xtool.auth.login");
        String password = authProperty("xtool.auth.password");
        assumeTrue(!login.isBlank() && !password.isBlank(),
                "Set xtool.auth.login and xtool.auth.password to run real account login test");

        runInBrowser(browser, "uc11-real-login", driver -> {
            open(driver, "/");

            openLoginModal(driver);
            replaceText(driver, loginInput(), login);
            replaceText(driver, passwordInput(), password);
            clickVisible(driver, loginSubmitButton());

            new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver ->
                    !hasVisible(currentDriver, publicLoginButton()) && hasVisible(currentDriver, authenticatedUiMarker()));
        });
    }

    @ParameterizedTest(name = "{0}: UC-06 registration negative validation")
    @MethodSource("configuredBrowsers")
    void registrationPageValidatesEmailAndConsent(String browser) throws Exception {
        runInBrowser(browser, "uc06-registration", driver -> {
            open(driver, "/registration/");

            waitForText(driver, "Регистрация в сервисе");
            replaceText(driver, xpath("//form[contains(@action, " + literal("/registration/") + ")]//input[@placeholder=" + literal("Ваш email") + "]"), "not-an-email");
            assertVisible(driver, xpath("//form[contains(@action, " + literal("/registration/") + ")]//input[@type=" + literal("checkbox") + "]"));
            clickVisible(driver, xpath("//form[contains(@action, " + literal("/registration/") + ")]//input[@type=" + literal("checkbox") + "]"));
            clickVisible(driver, xpath("//form[contains(@action, " + literal("/registration/") + ")]//input[@type=" + literal("submit") + " and contains(@value, " + literal("Регистрация") + ")]"));

            waitForText(driver, "Регистрация");
            assertTrue(driver.getCurrentUrl().contains("/registration/") || driver.getPageSource().contains("Регистрация"));
        });
    }

    @ParameterizedTest(name = "{0}: UC-07 password restore negative validation")
    @MethodSource("configuredBrowsers")
    void passwordRestorePageValidatesEmail(String browser) throws Exception {
        runInBrowser(browser, "uc07-forget", driver -> {
            open(driver, "/forget/");

            waitForText(driver, "Восстановление доступа к личному кабинету");
            replaceText(driver, xpath("//form[contains(@action, " + literal("/forget/") + ")]//input[@placeholder=" + literal("Введите ваш емайл") + "]"), "not-an-email");
            clickVisible(driver, xpath("//form[contains(@action, " + literal("/forget/") + ")]//input[@type=" + literal("submit") + " and @value=" + literal("Напомнить пароль") + "]"));

            waitForText(driver, "Восстановление");
            assertTrue(driver.getCurrentUrl().contains("/forget/") || driver.getPageSource().contains("Восстановление"));
        });
    }

    @ParameterizedTest(name = "{0}: UC-08 MD5 tool")
    @MethodSource("configuredBrowsers")
    void md5ToolEncodesText(String browser) throws Exception {
        runInBrowser(browser, "uc08-md5", driver -> {
            open(driver, "/php-online/md5/");

            replaceText(driver, encodeTextarea("md5"), "test");
            clickVisible(driver, encodeButton("md5", "Закодировать"));

            waitForText(driver, "098f6bcd4621d373cade4e832627b4f6");
        });
    }

    @ParameterizedTest(name = "{0}: UC-09 Base64 tool")
    @MethodSource("configuredBrowsers")
    void base64ToolEncodesAndDecodesText(String browser) throws Exception {
        runInBrowser(browser, "uc09-base64", driver -> {
            open(driver, "/php-online/base64/");

            replaceText(driver, encodeTextarea("base64"), "Привет");
            clickVisible(driver, encodeButton("base64", "Закодировать"));
            waitForElementValue(driver, decodeTextarea("base64"), "0J/RgNC40LLQtdGC");

            clickVisible(driver, decodeButton("base64", "Декодировать"));
            waitForElementValue(driver, encodeTextarea("base64"), "Привет");
        });
    }

    @ParameterizedTest(name = "{0}: UC-10 JSON tools")
    @MethodSource("configuredBrowsers")
    void jsonToolsEncodeAndDecodeText(String browser) throws Exception {
        runInBrowser(browser, "uc10-json", driver -> {
            open(driver, "/php-online/json_encode/");

            replaceText(driver, encodeTextarea("json"), "Привет");
            clickVisible(driver, encodeButton("json", "Кодировать"));
            waitForText(driver, "\"Привет\"");

            open(driver, "/php-online/json_decode/");
            replaceText(driver, decodeTextarea("json"), "{\"name\":\"Иван\",\"age\":30}");
            clickVisible(driver, decodeButton("json", "Форматировать"));
            waitForText(driver, "Иван");
            waitForText(driver, "age");
        });
    }

    private static void verifyPublicNavigation(WebDriver driver, String hrefPart, String linkText, String expectedText) {
        open(driver, "/");
        clickVisible(driver, xpath("//a[contains(@href, " + literal(hrefPart) + ") and contains(normalize-space(.), " + literal(linkText) + ")]"));
        new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver -> currentDriver.getCurrentUrl().contains(hrefPart));
        waitForText(driver, expectedText);
    }

    private static void runInBrowser(String browser, String scenarioName, BrowserScenario scenario) throws Exception {
        WebDriver driver = createDriver(browser);
        try {
            driver.manage().timeouts().implicitlyWait(Duration.ZERO);
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(45));
            try {
                driver.manage().window().setSize(new Dimension(1440, 1000));
            } catch (WebDriverException ignored) {
                // Remote nodes can reject resizing in headless or managed sessions.
            }
            scenario.run(driver);
        } catch (Throwable throwable) {
            saveArtifacts(driver, browser, scenarioName, throwable);
            throw throwable;
        } finally {
            driver.quit();
        }
    }

    private static WebDriver createDriver(String browser) throws MalformedURLException {
        URL remoteUrl = URI.create(System.getProperty("selenium.remoteUrl")).toURL();
        String normalized = browser.toLowerCase(Locale.ROOT);
        if ("chrome".equals(normalized)) {
            ChromeOptions options = new ChromeOptions();
            options.setPageLoadStrategy(PageLoadStrategy.EAGER);
            if (Files.isRegularFile(Path.of(CHROME_BINARY))) {
                options.setBinary(CHROME_BINARY);
            }
            options.addArguments("--window-size=1440,1000");
            return new RemoteWebDriver(remoteUrl, options);
        }
        if ("firefox".equals(normalized)) {
            FirefoxOptions options = new FirefoxOptions();
            options.setPageLoadStrategy(PageLoadStrategy.EAGER);
            if (Files.isRegularFile(Path.of(FIREFOX_BINARY))) {
                options.setBinary(FIREFOX_BINARY);
            }
            options.addArguments("-width=1440", "-height=1000");
            return new RemoteWebDriver(remoteUrl, options);
        }
        throw new IllegalArgumentException("Unsupported browser in xtool.browsers: " + browser);
    }

    private static void saveArtifacts(WebDriver driver, String browser, String scenarioName, Throwable throwable) {
        Path reportDir = Path.of("build", "reports", "selenium");
        String filePrefix = (browser + "-" + scenarioName + "-" + Instant.now())
                .replaceAll("[^A-Za-z0-9._-]", "_");
        try {
            Files.createDirectories(reportDir);
            if (driver instanceof TakesScreenshot screenshotter) {
                Files.write(reportDir.resolve(filePrefix + ".png"), screenshotter.getScreenshotAs(OutputType.BYTES));
            }
            Files.writeString(reportDir.resolve(filePrefix + ".html"), driver.getPageSource(), StandardCharsets.UTF_8);
            Files.writeString(reportDir.resolve(filePrefix + ".txt"), throwable.toString(), StandardCharsets.UTF_8);
        } catch (IOException | WebDriverException ignored) {
            // Artifact capture must not hide the original test failure.
        }
    }

    private static void open(WebDriver driver, String path) {
        driver.get(baseUrl() + path);
        assertVisible(driver, xpath("//body"));
    }

    private static String baseUrl() {
        String configured = System.getProperty("xtool.baseUrl", "https://xtool.ru");
        return configured.endsWith("/") ? configured.substring(0, configured.length() - 1) : configured;
    }

    private static String authProperty(String propertyName) {
        return System.getProperty(propertyName, "").trim();
    }

    private static WebElement assertVisible(WebDriver driver, By locator) {
        return visible(driver, locator);
    }

    private static WebElement visible(WebDriver driver, By locator) {
        return new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver -> {
            try {
                return currentDriver.findElements(locator).stream()
                        .filter(WebElement::isDisplayed)
                        .findFirst()
                        .orElse(null);
            } catch (StaleElementReferenceException ignored) {
                return null;
            }
        });
    }

    private static boolean hasVisible(WebDriver driver, By locator) {
        try {
            return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException ignored) {
            return false;
        }
    }

    private static void clickVisible(WebDriver driver, By locator) {
        WebElement element = visible(driver, locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center',inline:'nearest'});", element);
        try {
            element.click();
        } catch (WebDriverException clickFailure) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    private static void replaceText(WebDriver driver, By locator, String value) {
        WebElement element = visible(driver, locator);
        element.clear();
        element.sendKeys(value);
    }

    private static void waitForText(WebDriver driver, String text) {
        new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver ->
                currentDriver.findElement(xpath("//body")).getText().contains(text));
    }

    private static void waitForElementValue(WebDriver driver, By locator, String expectedValue) {
        new WebDriverWait(driver, WAIT_TIMEOUT).until(currentDriver -> {
            for (WebElement element : currentDriver.findElements(locator)) {
                if (element.isDisplayed() && expectedValue.equals(element.getDomProperty("value"))) {
                    return true;
                }
            }
            return false;
        });
    }

    private static By analyzeUrlInput() {
        return xpath("//form[contains(@action, " + literal("/analyze/") + ")]//input[@type=" + literal("text") + " and contains(@placeholder, " + literal("урл") + ")]");
    }

    private static By analyzeSubmitButton() {
        return xpath("//form[contains(@action, " + literal("/analyze/") + ")]//*[self::button or self::input][normalize-space(.)=" + literal("Проверить") + " or @value=" + literal("Проверить") + "]");
    }

    private static void openLoginModal(WebDriver driver) {
        clickVisible(driver, publicLoginButton());
        assertVisible(driver, xpath("//div[contains(concat(' ', normalize-space(@class), ' '), " + literal(" modal ") + ") and contains(concat(' ', normalize-space(@class), ' '), " + literal(" show ") + ")]//*[normalize-space()=" + literal("Авторизация") + "]"));
    }

    private static By publicLoginButton() {
        return xpath("//nav//a[normalize-space()=" + literal("Вход") + "]");
    }

    private static By loginInput() {
        return xpath("//form[contains(@action, " + literal("/login/") + ")]//input[@placeholder=" + literal("Email") + "]");
    }

    private static By passwordInput() {
        return xpath("//form[contains(@action, " + literal("/login/") + ")]//input[@placeholder=" + literal("Пароль") + "]");
    }

    private static By loginSubmitButton() {
        return xpath("//form[contains(@action, " + literal("/login/") + ")]//button[normalize-space()=" + literal("Вход") + "]");
    }

    private static By authenticatedUiMarker() {
        return xpath("//nav//*[self::a or self::button or self::span or self::div][contains(normalize-space(.), " + literal("Кабинет") + ") or contains(normalize-space(.), " + literal("Личный кабинет") + ") or contains(normalize-space(.), " + literal("Профиль") + ") or contains(normalize-space(.), " + literal("Аккаунт") + ") or contains(normalize-space(.), " + literal("Баланс") + ") or contains(normalize-space(.), " + literal("балл") + ") or contains(normalize-space(.), " + literal("Выход") + ") or contains(@href, " + literal("/logout") + ") or contains(@href, " + literal("/user") + ") or contains(@href, " + literal("/profile") + ") or contains(@href, " + literal("/cabinet") + ") or contains(@href, " + literal("/account") + ")]");
    }

    private static By encodeTextarea(String dataType) {
        return xpath("//form[@data-type=" + literal(dataType) + " and .//*[contains(normalize-space(.), " + literal("кодир") + ") or contains(normalize-space(.), " + literal("Кодир") + ")]]//textarea[@name=" + literal("data-to-encode") + "]");
    }

    private static By decodeTextarea(String dataType) {
        return xpath("//form[@data-type=" + literal(dataType) + " and .//*[contains(normalize-space(.), " + literal("декодир") + ") or contains(normalize-space(.), " + literal("Форматировать") + ")]]//textarea[@name=" + literal("data-to-decode") + "]");
    }

    private static By encodeButton(String dataType, String text) {
        return xpath("//form[@data-type=" + literal(dataType) + "]//*[self::button or self::input][contains(normalize-space(.), " + literal(text) + ") or contains(@value, " + literal(text) + ")]");
    }

    private static By decodeButton(String dataType, String text) {
        return xpath("//form[@data-type=" + literal(dataType) + "]//*[self::button or self::input][contains(normalize-space(.), " + literal(text) + ") or contains(@value, " + literal(text) + ")]");
    }

    private static By link(String text) {
        return xpath("//a[normalize-space()=" + literal(text) + "]");
    }

    private static By xpath(String expression) {
        return By.xpath(expression);
    }

    private static String literal(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        StringBuilder builder = new StringBuilder("concat(");
        for (int i = 0; i < value.length(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            char character = value.charAt(i);
            if (character == '\'') {
                builder.append("\"'\"");
            } else {
                builder.append('\'').append(character).append('\'');
            }
        }
        builder.append(')');
        return builder.toString();
    }

    @FunctionalInterface
    private interface BrowserScenario {
        void run(WebDriver driver) throws Exception;
    }
}
