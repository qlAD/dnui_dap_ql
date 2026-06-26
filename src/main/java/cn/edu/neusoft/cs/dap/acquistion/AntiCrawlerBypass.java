package cn.edu.neusoft.cs.dap.acquistion;

import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.io.*;
import java.net.URL;
import java.time.Duration;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 反爬绕过工具类
 * 使用 Selenium 模拟真实浏览器访问目标网站，获取 cookies 和 User-Agent，
 * 供 Jsoup 等 HTTP 客户端使用以绕过反爬机制。
 * <p>
 * 工作流程：
 * 1. 自动检测本地 Edge 浏览器版本
 * 2. 自动下载匹配版本的 WebDriver（如本地没有）
 * 3. 启动 Edge 浏览器（headless 或有界面模式）
 * 4. 访问目标网站，等待页面加载完成（包括可能的滑块验证）
 * 5. 如果出现滑块验证码，在有界面模式下需手动完成验证
 * 6. 从浏览器中提取 cookies
 * 7. 关闭浏览器，返回 cookies 供后续请求使用
 */
public class AntiCrawlerBypass {

    /**
     * 获取到的 Cookie 字符串
     */
    private String cookieStr;

    /**
     * 获取到的 User-Agent
     */
    private String userAgent;

    /**
     * 浏览器驱动
     */
    private WebDriver driver;

    /**
     * EdgeDriver 路径，设为 null 则自动下载匹配版本
     */
    private String edgeDriverPath = null;

    /**
     * WebDriver 存放目录
     */
    private static final String WEBDRIVER_DIR = "C:/webdriver-win64";

    /**
     * 是否使用无头模式（无头模式下无法手动完成滑块验证）
     */
    private boolean headless = false;

    /**
     * 等待页面加载的超时时间（秒）
     */
    private int pageLoadTimeout = 30;

    /**
     * 等待手动验证的超时时间（秒）
     */
    private int captchaTimeout = 60;

    public AntiCrawlerBypass() {
    }

    public AntiCrawlerBypass(boolean headless) {
        this.headless = headless;
    }

    /**
     * 启动浏览器并访问目标URL，获取 cookies 和 User-Agent
     *
     * @param targetUrl 目标网站URL
     * @return 当前 AntiCrawlerBypass 实例（链式调用）
     */
    public AntiCrawlerBypass bypass(String targetUrl) {
        System.out.println("[AntiCrawlerBypass] 正在启动浏览器...");

        // 初始化浏览器
        initDriver();

        try {
            // 访问目标页面
            System.out.println("[AntiCrawlerBypass] 正在访问: " + targetUrl);
            driver.get(targetUrl);

            // 等待页面初始加载
            Thread.sleep(3000);

            // 检测是否有验证码
            boolean hasCaptcha = detectCaptcha();

            if (hasCaptcha && !headless) {
                System.out.println("[AntiCrawlerBypass] 检测到滑块验证码，请在浏览器中手动完成验证...");
                System.out.println("[AntiCrawlerBypass] 等待验证完成（最多" + captchaTimeout + "秒）...");

                // 轮询等待验证完成
                long startTime = System.currentTimeMillis();
                while (System.currentTimeMillis() - startTime < captchaTimeout * 1000L) {
                    Thread.sleep(2000);
                    // 检查验证码是否消失
                    if (!detectCaptcha()) {
                        System.out.println("[AntiCrawlerBypass] 验证已完成！");
                        break;
                    }
                }

                // 验证完成后额外等待页面加载
                Thread.sleep(3000);
            } else if (hasCaptcha && headless) {
                System.out.println("[AntiCrawlerBypass] 无头模式下检测到验证码，无法自动处理，建议使用有界面模式");
            }

            // 提取 cookies
            extractCookies();

            // 提取 User-Agent
            extractUserAgent();

            System.out.println("[AntiCrawlerBypass] Cookies 和 User-Agent 获取成功");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[AntiCrawlerBypass] 等待被中断: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[AntiCrawlerBypass] 绕过反爬时出错: " + e.getMessage());
            e.printStackTrace();
        }

        return this;
    }

    /**
     * 初始化 Edge 浏览器驱动
     * 自动检测本地 Edge 版本并下载匹配的 WebDriver
     */
    private void initDriver() {
        EdgeOptions options = new EdgeOptions();

        if (headless) {
            options.addArguments("--headless=new");
        }

        // 反检测参数
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1920,1080");

        // 设置合理的 User-Agent（使用当前 Edge 版本号）
        String edgeVersion = getEdgeVersion();
        String majorVersion = getMajorVersion(edgeVersion);
        String uaVersion = edgeVersion != null ? edgeVersion : "148.0.0.0";
        options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + uaVersion + " Safari/537.36 Edg/" + uaVersion);

        // 设置 WebDriver 路径
        String driverPath = resolveDriverPath(majorVersion);
        if (driverPath != null) {
            System.setProperty("webdriver.edge.driver", driverPath);
            System.out.println("[AntiCrawlerBypass] 使用 WebDriver: " + driverPath);
        } else {
            System.err.println("[AntiCrawlerBypass] 无法获取匹配的 WebDriver，程序退出");
            throw new RuntimeException("无法获取 Edge " + majorVersion + " 对应的 WebDriver");
        }

        driver = new EdgeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageLoadTimeout));
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));

        // 移除 webdriver 标识，防止被检测
        try {
            ((EdgeDriver) driver).executeScript(
                    "Object.defineProperty(navigator, 'webdriver', {get: () => undefined})"
            );
        } catch (Exception e) {
            // 忽略执行脚本失败的异常
        }
    }

    /**
     * 解析 WebDriver 路径：优先使用手动指定的路径，否则自动检测并下载
     *
     * @param majorVersion Edge 主版本号（如 "148"）
     * @return WebDriver 可执行文件路径，失败返回 null
     */
    private String resolveDriverPath(String majorVersion) {
        // 1. 如果手动指定了路径，直接使用
        if (edgeDriverPath != null && !edgeDriverPath.isEmpty()) {
            File f = new File(edgeDriverPath);
            if (f.exists()) {
                return edgeDriverPath;
            }
            System.err.println("[AntiCrawlerBypass] 指定的 WebDriver 路径不存在: " + edgeDriverPath);
        }

        // 2. 检查本地是否已有匹配版本的 WebDriver
        String targetDir = WEBDRIVER_DIR + "/edgedriver_" + majorVersion;
        String driverExe = targetDir + "/msedgedriver.exe";
        File driverFile = new File(driverExe);
        if (driverFile.exists()) {
            System.out.println("[AntiCrawlerBypass] 找到本地 WebDriver: " + driverExe);
            return driverExe;
        }

        // 3. 自动下载匹配版本的 WebDriver
        System.out.println("[AntiCrawlerBypass] 本地未找到 Edge " + majorVersion + " 的 WebDriver，正在下载...");
        return downloadDriver(majorVersion, targetDir);
    }

    /**
     * 下载匹配版本的 Edge WebDriver
     *
     * @param majorVersion Edge 主版本号
     * @param targetDir    存放目录
     * @return 下载后的驱动路径，失败返回 null
     */
    private String downloadDriver(String majorVersion, String targetDir) {
        try {
            // Edge 148+ 使用新的下载 URL 格式
            // 旧格式: https://msedgedriver.azureedge.net/LATEST_RELEASE_148_WINDOWS
            // 新格式: https://msedgedriver.azureedge.net/148.0.3967.96/msedgedriver.zip
            // 我们需要先获取最新版本号，然后下载

            // 尝试多个 CDN 源
            String versionUrl = null;
            String downloadUrl = null;
            String exactVersion = null;

            // 方案1: 尝试从 registry 获取完整版本号，直接构造下载链接
            String fullVersion = getEdgeVersion();
            if (fullVersion != null && fullVersion.startsWith(majorVersion + ".")) {
                exactVersion = fullVersion;
                System.out.println("[AntiCrawlerBypass] 检测到 Edge 完整版本: " + exactVersion);
                downloadUrl = "https://msedgedriver.microsoft.com/" + exactVersion + "/edgedriver_win64.zip";
            }

            // 方案2: 尝试使用 npmmirror 镜像（国内可访问）
            String mirrorVersionUrl = "https://registry.npmmirror.com/-/binary/edgedriver/" + majorVersion + ".0.0.0";

            // 先尝试直接下载（使用完整版本号）
            if (downloadUrl != null) {
                File zipFile = new File(targetDir + "/edgedriver.zip");
                System.out.println("[AntiCrawlerBypass] 正在从微软CDN下载: " + downloadUrl);

                if (downloadFile(downloadUrl, zipFile)) {
                    return unzipDriver(zipFile, targetDir);
                }
                System.out.println("[AntiCrawlerBypass] 微软CDN下载失败，尝试镜像源...");
            }

            // 尝试 npmmirror 镜像
            System.out.println("[AntiCrawlerBypass] 正在从 npmmirror 镜像下载...");
            // npmmirror 的 edgedriver 下载链接格式
            String mirrorDownloadUrl = "https://cdn.npmmirror.com/binaries/edgedriver/" + majorVersion + ".0/edgedriver_win64.zip";
            File zipFile = new File(targetDir + "/edgedriver.zip");
            if (downloadFile(mirrorDownloadUrl, zipFile)) {
                return unzipDriver(zipFile, targetDir);
            }

            // 尝试 Chrome for Testing (如果 Edge WebDriver 无法下载)
            System.out.println("[AntiCrawlerBypass] npmmirror 也失败了，尝试 Google CDN...");
            // 尝试使用 LATEST_RELEASE 获取版本
            versionUrl = "https://msedgedriver.azureedge.net/LATEST_RELEASE_" + majorVersion + "_WINDOWS";
            String latestVersion = fetchUrlContent(versionUrl);
            if (latestVersion != null) {
                latestVersion = latestVersion.trim();
                System.out.println("[AntiCrawlerBypass] 获取到最新版本号: " + latestVersion);
                downloadUrl = "https://msedgedriver.microsoft.com/" + latestVersion + "/edgedriver_win64.zip";
                System.out.println("[AntiCrawlerBypass] 正在下载: " + downloadUrl);
                if (downloadFile(downloadUrl, zipFile)) {
                    return unzipDriver(zipFile, targetDir);
                }
            }

            System.err.println("[AntiCrawlerBypass] 所有下载源均失败，请手动下载 WebDriver");
            System.err.println("[AntiCrawlerBypass] 下载地址: https://developer.microsoft.com/en-us/microsoft-edge/tools/webdriver/");
            System.err.println("[AntiCrawlerBypass] 下载后解压到: " + targetDir);
            return null;

        } catch (Exception e) {
            System.err.println("[AntiCrawlerBypass] 下载 WebDriver 时出错: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 下载文件到本地
     */
    private boolean downloadFile(String urlStr, File targetFile) {
        try {
            targetFile.getParentFile().mkdirs();
            System.out.println("[AntiCrawlerBypass] 下载中: " + urlStr);

            URL url = new URL(urlStr);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(120000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                System.out.println("[AntiCrawlerBypass] 下载失败，HTTP状态码: " + responseCode);
                return false;
            }

            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(targetFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytes = 0;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                    totalBytes += bytesRead;
                }
                System.out.println("[AntiCrawlerBypass] 下载完成，文件大小: " + (totalBytes / 1024) + " KB");
            }
            return true;
        } catch (Exception e) {
            System.out.println("[AntiCrawlerBypass] 下载失败: " + e.getMessage());
            if (targetFile.exists()) {
                targetFile.delete();
            }
            return false;
        }
    }

    /**
     * 解压 WebDriver zip 文件
     */
    private String unzipDriver(File zipFile, String targetDir) {
        try {
            File dir = new File(targetDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    File outFile = new File(dir, entry.getName());
                    if (entry.isDirectory()) {
                        outFile.mkdirs();
                    } else {
                        // 确保父目录存在
                        outFile.getParentFile().mkdirs();
                        try (FileOutputStream fos = new FileOutputStream(outFile)) {
                            byte[] buffer = new byte[8192];
                            int len;
                            while ((len = zis.read(buffer)) > 0) {
                                fos.write(buffer, 0, len);
                            }
                        }
                    }
                    zis.closeEntry();
                }
            }

            // 删除 zip 文件
            zipFile.delete();

            // 查找 msedgedriver.exe
            String driverExe = targetDir + "/msedgedriver.exe";
            File driverFile = new File(driverExe);
            if (!driverFile.exists()) {
                // 可能在子目录中
                driverFile = findFile(dir, "msedgedriver.exe");
                if (driverFile != null) {
                    driverExe = driverFile.getAbsolutePath();
                } else {
                    System.err.println("[AntiCrawlerBypass] 解压后未找到 msedgedriver.exe");
                    return null;
                }
            }

            System.out.println("[AntiCrawlerBypass] WebDriver 已就绪: " + driverExe);
            return driverExe;

        } catch (Exception e) {
            System.err.println("[AntiCrawlerBypass] 解压 WebDriver 失败: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 在目录中递归查找文件
     */
    private File findFile(File dir, String name) {
        File[] files = dir.listFiles();
        if (files == null) return null;
        for (File f : files) {
            if (f.isDirectory()) {
                File found = findFile(f, name);
                if (found != null) return found;
            } else if (f.getName().equals(name)) {
                return f;
            }
        }
        return null;
    }

    /**
     * 获取 URL 内容（用于获取 LATEST_RELEASE 版本号）
     */
    private String fetchUrlContent(String urlStr) {
        try {
            URL url = new URL(urlStr);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            if (conn.getResponseCode() != 200) {
                return null;
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                return reader.readLine();
            }
        } catch (Exception e) {
            System.out.println("[AntiCrawlerBypass] 获取版本号失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 获取本地安装的 Edge 浏览器版本号
     *
     * @return 版本号字符串（如 "148.0.3967.96"），获取失败返回 null
     */
    private String getEdgeVersion() {
        // 方法1: 从注册表获取
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "cmd", "/c", "reg", "query",
                    "\"HKEY_CURRENT_USER\\Software\\Microsoft\\Edge\\BLBeacon\"",
                    "/v", "version"
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("version")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 3) {
                        String version = parts[parts.length - 1];
                        System.out.println("[AntiCrawlerBypass] 检测到 Edge 版本: " + version);
                        process.waitFor();
                        return version;
                    }
                }
            }
            process.waitFor();
        } catch (Exception e) {
            System.out.println("[AntiCrawlerBypass] 注册表检测失败: " + e.getMessage());
        }

        // 方法2: 从安装路径获取
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "cmd", "/c", "\"C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe\" --version"
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line = reader.readLine();
            if (line != null) {
                String version = line.replaceAll("[^0-9.]", "").trim();
                System.out.println("[AntiCrawlerBypass] 检测到 Edge 版本: " + version);
                process.waitFor();
                return version;
            }
            process.waitFor();
        } catch (Exception e) {
            // 忽略
        }

        // 方法3: 尝试另一个注册表位置
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "cmd", "/c", "reg", "query",
                    "\"HKEY_LOCAL_MACHINE\\SOFTWARE\\WOW6432Node\\Microsoft\\Edge\\BLBeacon\"",
                    "/v", "version"
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("version")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 3) {
                        String version = parts[parts.length - 1];
                        System.out.println("[AntiCrawlerBypass] 检测到 Edge 版本: " + version);
                        process.waitFor();
                        return version;
                    }
                }
            }
            process.waitFor();
        } catch (Exception e) {
            // 忽略
        }

        return null;
    }

    /**
     * 从完整版本号中提取主版本号
     *
     * @param version 完整版本号（如 "148.0.3967.96"）
     * @return 主版本号（如 "148"），失败返回 "148"
     */
    private String getMajorVersion(String version) {
        if (version != null && version.contains(".")) {
            return version.split("\\.")[0];
        }
        return "148";
    }

    /**
     * 检测页面是否出现了验证码
     * 好大夫的反爬验证码特征：页面包含支付宝验证码相关元素
     *
     * @return true 表示检测到验证码
     */
    private boolean detectCaptcha() {
        try {
            String pageSource = driver.getPageSource();
            // 好大夫使用支付宝蚂蚁安全验证码，页面中会包含以下特征
            return pageSource.contains("captcha") ||
                    pageSource.contains("disposeAction") ||
                    pageSource.contains("antwaf") ||
                    pageSource.contains("alipay-prod-captcha");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从浏览器中提取 cookies
     */
    private void extractCookies() {
        Set<Cookie> cookies = driver.manage().getCookies();
        StringBuilder sb = new StringBuilder();
        for (Cookie cookie : cookies) {
            sb.append(cookie.getName()).append("=").append(cookie.getValue()).append(";");
        }
        this.cookieStr = sb.toString();
        System.out.println("[AntiCrawlerBypass] 获取到 Cookies: " + cookieStr);
    }

    /**
     * 从浏览器中提取 User-Agent
     */
    private void extractUserAgent() {
        try {
            this.userAgent = (String) ((EdgeDriver) driver).executeScript("return navigator.userAgent");
        } catch (Exception e) {
            this.userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36 Edg/148.0.0.0";
        }
        System.out.println("[AntiCrawlerBypass] 获取到 User-Agent: " + userAgent);
    }

    /**
     * 关闭浏览器，释放资源
     */
    public void close() {
        if (driver != null) {
            try {
                driver.quit();
                System.out.println("[AntiCrawlerBypass] 浏览器已关闭");
            } catch (Exception e) {
                System.err.println("[AntiCrawlerBypass] 关闭浏览器时出错: " + e.getMessage());
            }
        }
    }

    // ==================== Getter 方法 ====================

    public String getCookieStr() {
        return cookieStr;
    }

    public String getUserAgent() {
        return userAgent;
    }

    // ==================== Setter 方法 ====================

    public AntiCrawlerBypass setHeadless(boolean headless) {
        this.headless = headless;
        return this;
    }

    public AntiCrawlerBypass setEdgeDriverPath(String path) {
        this.edgeDriverPath = path;
        return this;
    }

    public AntiCrawlerBypass setCaptchaTimeout(int captchaTimeout) {
        this.captchaTimeout = captchaTimeout;
        return this;
    }

    public AntiCrawlerBypass setPageLoadTimeout(int pageLoadTimeout) {
        this.pageLoadTimeout = pageLoadTimeout;
        return this;
    }

    /**
     * 测试方法：独立运行验证反爬绕过是否成功
     */
    public static void main(String[] args) {
        String targetUrl = "https://www.haodf.com/citiao/list-jibing-neike.html?from=zhishi";

        AntiCrawlerBypass bypass = new AntiCrawlerBypass()
                .setCaptchaTimeout(120);

        try {
            bypass.bypass(targetUrl);

            System.out.println("\n===== 绕过结果 =====");
            System.out.println("Cookie: " + bypass.getCookieStr());
            System.out.println("User-Agent: " + bypass.getUserAgent());

        } finally {
            bypass.close();
        }
    }
}
