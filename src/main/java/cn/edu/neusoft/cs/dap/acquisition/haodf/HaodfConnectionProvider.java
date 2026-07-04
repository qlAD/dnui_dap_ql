package cn.edu.neusoft.cs.dap.acquisition.haodf;

import cn.edu.neusoft.cs.dap.acquisition.AntiCrawlerBypass;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 好大夫连接工厂，负责管理完整的 Jsoup Connection。
 */
public class HaodfConnectionProvider {

    private static final Logger logger = LoggerFactory.getLogger(HaodfConnectionProvider.class);

    private String cookieStr;
    private String userAgentStr;

    /**
     * 构建完整的 Jsoup Connection。
     */
    public Connection getConnectionWithCookies(String url) {
        Connection connection = Jsoup.connect(url)
                .timeout(15000)
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .followRedirects(true);

        doAntiCrawlerBypass();

        if (cookieStr != null && !cookieStr.isEmpty()) {
            connection.header("Cookie", cookieStr);
        }

        if (userAgentStr != null && !userAgentStr.isEmpty()) {
            connection.header("User-Agent", userAgentStr);
        } else {
            connection.header("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
                            + " (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36 Edg/148.0.0.0");
        }

        connection.header("Accept",
                "text/html,application/xhtml+xml,application/xml;q=0.9,"
                        + "image/avif,image/webp,image/apng,*/*;q=0.8,"
                        + "application/signed-exchange;v=b3;q=0.7");
        connection.header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
        connection.header("Accept-Encoding", "gzip, deflate, br");
        connection.header("Connection", "keep-alive");
        connection.header("Upgrade-Insecure-Requests", "1");
        connection.header("Sec-Fetch-Dest", "document");
        connection.header("Sec-Fetch-Mode", "navigate");
        connection.header("Sec-Fetch-Site", "none");
        connection.header("Sec-Fetch-User", "?1");
        connection.header("sec-ch-ua",
                "\"Not/A)Brand\";v=\"8\", \"Chromium\";v=\"148\", \"Microsoft Edge\";v=\"148\"");
        connection.header("sec-ch-ua-mobile", "?0");
        connection.header("sec-ch-ua-platform", "\"Windows\"");
        connection.header("Referer", "https://www.haodf.com/");

        return connection;
    }

    /**
     * 检测到反爬拦截时尝试刷新 Cookie。
     */
    public synchronized boolean refreshCookiesIfNeeded(String body) {
        if (body != null && HaodfPageParser.isAntiCrawlerBlock(body)) {
            logger.warn("检测到反爬拦截，Cookie 可能已过期，尝试刷新...");
            cookieStr = null;
            try {
                doAntiCrawlerBypass();
                logger.info("Cookie 刷新成功");
                return true;
            } catch (Exception e) {
                logger.error("Cookie 刷新失败: {}", e.getMessage());
                return false;
            }
        }
        return false;
    }

    /**
     * 执行反爬绕过：启动 Edge 浏览器 → 人工验证 → 提取 Cookie 和 User-Agent。
     */
    private synchronized void doAntiCrawlerBypass() {
        if (cookieStr != null && !cookieStr.isEmpty()) {
            return;
        }
        AntiCrawlerBypass bypass = null;
        try {
            bypass = new AntiCrawlerBypass()
                    .setCaptchaTimeout(120);
            bypass.bypass("https://www.haodf.com/citiao/list-jibing-neike.html?from=zhishi");

            cookieStr = bypass.getCookieStr();
            userAgentStr = bypass.getUserAgent();

            if (cookieStr == null || cookieStr.isEmpty()) {
                throw new RuntimeException("未能获取到 Cookies，请检查浏览器和网络后重试");
            }
            logger.info("cookieStr:{}", cookieStr);
            logger.info("userAgentStr:{}", userAgentStr);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("反爬绕过初始化失败: " + e.getMessage(), e);
        } finally {
            if (bypass != null) {
                bypass.close();
            }
        }
    }
}
