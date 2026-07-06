package cn.edu.neusoft.cs.dap.acquisition.local;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 本地网站 HTTP 连接工厂。
 */
public class LocalConnectionProvider {

    private static final Logger log = LoggerFactory.getLogger(LocalConnectionProvider.class);
    private static final int TIMEOUT_MS = 30_000;

    private static final String DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
                    + " (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36";

    private final String userAgent;
    private String cookieHeader;

    public LocalConnectionProvider() {
        this(DEFAULT_USER_AGENT);
    }

    public LocalConnectionProvider(String userAgent) {
        this.userAgent = (userAgent != null && !userAgent.isEmpty())
                ? userAgent
                : DEFAULT_USER_AGENT;
        log.info("User-Agent: {}", this.userAgent);
    }

    public void setJwtCookie(String jwtCookie) {
        if (jwtCookie != null && !jwtCookie.isEmpty()) {
            this.cookieHeader = "token=" + jwtCookie;
            log.info("JWT cookie 已注入, 后续请求将携带认证信息");
        }
    }

    public boolean isAuthenticated() {
        return cookieHeader != null;
    }

    public Connection getConnection(String url) {
        Connection conn = Jsoup.connect(url)
                .timeout(TIMEOUT_MS)
                .header("User-Agent", userAgent)
                .header("Accept",
                        "text/html,application/xhtml+xml,application/xml;q=0.9,"
                                + "image/avif,image/webp,image/apng,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .header("Accept-Encoding", "gzip, deflate")
                .header("Connection", "keep-alive")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", "document")
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", "none")
                .header("Sec-Fetch-User", "?1")
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .followRedirects(true);

        if (cookieHeader != null) {
            conn.header("Cookie", cookieHeader);
        }

        return conn;
    }
}
