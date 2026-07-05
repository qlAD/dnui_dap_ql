package cn.edu.neusoft.cs.dap.acquisition.local;

import cn.edu.neusoft.cs.dap.acquisition.AntiCrawlerBypass;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.util.Set;

/**
 * 本地疾病百科网站 Selenium 登录工具。
 */
public class LocalLoginHandler {

    private static final String BASE_URL = "http://127.0.0.1:3000";

    private final WebDriver driver;
    private String jwtCookie;

    public LocalLoginHandler() {
        String browserType = AntiCrawlerBypass.ensureDriver();

        if ("chrome".equals(browserType)) {
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--disable-blink-features=AutomationControlled");
            options.addArguments("--no-sandbox");
            options.addArguments("--window-size=1280,800");
            options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
            this.driver = new ChromeDriver(options);
        } else {
            EdgeOptions options = new EdgeOptions();
            options.addArguments("--disable-blink-features=AutomationControlled");
            options.addArguments("--no-sandbox");
            options.addArguments("--window-size=1280,800");
            options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
            this.driver = new EdgeDriver(options);
        }
    }

    /**
     * 自动注册新用户（表单提交）。
     */
    public boolean autoRegister(String username, String password) {
        System.out.println("[LocalLogin] 自动注册: " + username);
        driver.get(BASE_URL + "/register");
        waitForPageReady();

        try {
            WebElement usernameInput = driver.findElement(By.id("reg-username"));
            WebElement passwordInput = driver.findElement(By.id("reg-password"));
            WebElement confirmInput = driver.findElement(By.id("reg-confirm"));
            WebElement submitBtn = driver.findElement(By.cssSelector("button[type='submit']"));

            usernameInput.clear();
            usernameInput.sendKeys(username);
            sleep(200);
            passwordInput.clear();
            passwordInput.sendKeys(password);
            sleep(200);
            confirmInput.clear();
            confirmInput.sendKeys(password);
            sleep(200);

            submitBtn.click();

            if (waitForJwtCookie()) {
                System.out.println("[LocalLogin] 注册成功");
                return true;
            }
            System.err.println("[LocalLogin] 注册失败: 未收到 JWT cookie");
            return false;

        } catch (Exception e) {
            System.err.println("[LocalLogin] 注册异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 自动登录（表单提交）。
     */
    public boolean autoLogin(String username, String password) {
        System.out.println("[LocalLogin] 自动登录: " + username);
        driver.get(BASE_URL + "/login");
        waitForPageReady();

        try {
            WebElement usernameInput = driver.findElement(By.id("login-username"));
            WebElement passwordInput = driver.findElement(By.id("login-password"));
            WebElement submitBtn = driver.findElement(By.cssSelector("button[type='submit']"));

            usernameInput.clear();
            usernameInput.sendKeys(username);
            sleep(200);
            passwordInput.clear();
            passwordInput.sendKeys(password);
            sleep(200);

            submitBtn.click();

            if (waitForJwtCookie()) {
                System.out.println("[LocalLogin] 登录成功");
                return true;
            }
            return false;

        } catch (Exception e) {
            System.err.println("[LocalLogin] 登录异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 确保已登录：优先登录，失败则注册新账号。
     */
    public boolean ensureLogin(String username, String password) {
        if (autoLogin(username, password)) {
            return true;
        }
        System.out.println("[LocalLogin] 登录失败，尝试注册新账号...");
        return autoRegister(username, password);
    }

    /**
     * 等待 DOM 就绪 + React 水合完成。
     */
    private void waitForPageReady() {
        try {
            JavascriptExecutor js = (JavascriptExecutor) driver;
            for (int i = 0; i < 30; i++) {
                if ("complete".equals(js.executeScript("return document.readyState"))) {
                    break;
                }
                sleep(100);
            }
        } catch (Exception ignored) {
        }
        // 等 React 水合完成、事件处理器挂载
        sleep(1000);
    }

    /**
     * 轮询 cookie 直到找到 token，最长等待 10 秒。
     */
    private boolean waitForJwtCookie() {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            Set<Cookie> cookies = driver.manage().getCookies();
            for (Cookie cookie : cookies) {
                if ("token".equals(cookie.getName())) {
                    this.jwtCookie = cookie.getValue();
                    System.out.println("[LocalLogin] 已提取 JWT cookie");
                    return true;
                }
            }
            sleep(500);
        }
        System.err.println("[LocalLogin] 未检测到 JWT cookie");
        return false;
    }

    public String getJwtCookie() {
        return jwtCookie;
    }

    public void close() {
        if (driver != null) {
            try {
                driver.quit();
                System.out.println("[LocalLogin] 浏览器已关闭");
            } catch (Exception e) {
                System.err.println("[LocalLogin] 关闭浏览器异常: " + e.getMessage());
            }
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
