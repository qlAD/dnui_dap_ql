package cn.edu.neusoft.cs.dap.acquisition.baidu;

import cn.edu.neusoft.cs.dap.acquisition.AntiCrawlerBypass;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * 百度搜索 Selenium 实现 —— 自动检测 Chrome / Edge 浏览器，
 * 搜索关键词并获取搜索结果。
 */
public class BaiduSearcher {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public BaiduSearcher() {
        // 自动检测浏览器并确保 WebDriver 可用（避免 SeleniumManager 网络不通报错）
        String browserType = AntiCrawlerBypass.ensureDriver();

        if ("chrome".equals(browserType)) {
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--disable-blink-features=AutomationControlled");
            options.addArguments("--no-sandbox");
            options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
            this.driver = new ChromeDriver(options);
        } else {
            EdgeOptions options = new EdgeOptions();
            options.addArguments("--disable-blink-features=AutomationControlled");
            options.addArguments("--no-sandbox");
            options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
            this.driver = new EdgeDriver(options);
        }

        this.driver.manage().window().maximize();
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    /**
     * 搜索关键词，返回搜索结果列表（标题 + URL）。
     */
    public List<SearchResult> search(String keyword) {
        // 直接使用百度搜索 URL，绕过首页搜索框交互（避免页面改版导致元素不可见）
        String searchUrl = "https://www.baidu.com/s?wd=" + java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8);
        driver.get(searchUrl);

        // 等待搜索结果容器出现
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".result.c-container")));

        List<WebElement> resultElements = driver.findElements(By.cssSelector(".result.c-container"));

        return resultElements.stream()
                .map(el -> {
                    try {
                        WebElement titleEl = el.findElement(By.cssSelector("h3 a"));
                        String title = titleEl.getText();
                        String url = titleEl.getAttribute("href");
                        return new SearchResult(title, url);
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(r -> r != null)
                .toList();
    }

    /**
     * 关闭浏览器。
     */
    public void close() {
        if (driver != null) {
            driver.quit();
        }
    }

    /**
     * 搜索结果实体。
     */
    public record SearchResult(String title, String url) {
        @Override
        public String toString() {
            return String.format("%s%n  -> %s", title, url);
        }
    }

    // ---------- 测试 ----------

    public static void main(String[] args) {
        BaiduSearcher searcher = new BaiduSearcher();
        try {
            List<SearchResult> results = searcher.search("Java Selenium 教程");
            System.out.println("========== 搜索结果（共 " + results.size() + " 条）==========");
            for (int i = 0; i < results.size(); i++) {
                System.out.printf("[%d] %s%n", i + 1, results.get(i));
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            searcher.close();
        }
    }
}
