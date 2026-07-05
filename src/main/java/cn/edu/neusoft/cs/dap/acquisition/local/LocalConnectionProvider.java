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

    private String cookieHeader;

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
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .followRedirects(true);

        if (cookieHeader != null) {
            conn.header("Cookie", cookieHeader);
        }

        return conn;
    }
}
