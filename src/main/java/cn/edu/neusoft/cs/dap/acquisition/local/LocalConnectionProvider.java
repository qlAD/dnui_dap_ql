package cn.edu.neusoft.cs.dap.acquisition.local;

import org.jsoup.Connection;
import org.jsoup.Jsoup;

/**
 * 本地网站 HTTP 连接工厂。
 */
public class LocalConnectionProvider {

    private static final int TIMEOUT_MS = 30_000;

    public Connection getConnection(String url) {
        return Jsoup.connect(url)
                .timeout(TIMEOUT_MS)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .followRedirects(true);
    }
}
