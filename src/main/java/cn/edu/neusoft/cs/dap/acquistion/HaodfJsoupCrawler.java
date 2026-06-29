package cn.edu.neusoft.cs.dap.acquistion;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class HaodfJsoupCrawler {
    private final static Logger logger = LoggerFactory.getLogger(HaodfJsoupCrawler.class);
    private static String cookieStr = null;
    private static String userAgentStr = null;

    public static void main(String[] arg) {
        System.out.println("========== 程序开始运行 ==========");
        try {
            // 使用获取到的 cookies 进行爬取
            HaodfJsoupCrawler crawler = new HaodfJsoupCrawler();
            crawler.crawler();
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("========== 程序运行结束 ==========");

    }

    /**
     * 先爬疾病大分类，最外层循环，每个循坏获取二级分类名称
     * 二级分类爬取，获得三级页面地址
     * 遍历三级页面内的三级分类，和里面的疾病
     * 进入疾病页面，获取具体疾病的数据。
     *
     * @description: 爬取好大夫在线的疾病数据
     * @param:
     * @return: void
     */
    public void crawler() {
        firstLevelCrawler();
    }

    private void firstLevelCrawler() {
        String url = "https://www.haodf.com/citiao/list-jibing-neike.html";
        Connection connect = this.getConnectionWithCookies(url);
        Document document = null;
        try {
            Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
            int code = response.statusCode();
            String body = response.body();

            // 检测是否被反爬拦截
            if (body.contains("captcha") || body.contains("antwaf") || body.contains("disposeAction")) {
                System.err.println("检测到反爬验证码！HTTP状态码: " + code);
                System.err.println("Cookies 可能已失效，请重新运行程序获取新的 Cookies");
                return;
            }

            document = response.parse();
            Elements elements = document.getElementsByClass("kstl");
            for (Element element : elements) {
                String eleText = element.select("a").text();
                String eleUrl = element.select("a").get(0).absUrl("href");
                System.out.println("L1-" + eleText + ":" + eleUrl);
                secondLevelCrawler(eleText, eleUrl);
            }
            // TODO
        } catch (IOException e) {
            logger.error(e.getStackTrace().toString());
            throw new RuntimeException(e);
        }
    }

    private void secondLevelCrawler(String categoryLevel1Name, String url) {
        if (!url.startsWith("https")) {
            url = "https://www.haodf.com" + url;
        }
        Connection connect = this.getConnectionWithCookies(url);
        Document document;
        try {
            Connection.Response response = connect.method(Connection.Method.GET)
                    .ignoreContentType(true)
                    .execute();
            document = response.parse();
            Elements elements = document.getElementsByClass("ksbd");
            if (elements != null && elements.size() > 0) {
                elements.get(0).getElementsByTag("a")
                        .forEach(element -> {
                            String text = element.text();
                            String href = element.absUrl("href");
                            System.out.println("--L2-" + text + ":" + href);
                            thirdLevelCrawler(categoryLevel1Name, text, href);
                        });
            }
        } catch (IOException e) {
            logger.error("爬取二级分类[" + categoryLevel1Name + "]页面异常", e);
            throw new RuntimeException("二级页面请求失败", e);
        }
    }

    private void thirdLevelCrawler(String categoryLevel1Name, String categoryLevel2Name, String url) {
        if (!url.startsWith("https")) {
            url = "https://www.haodf.com" + url;
        }
        Connection connect = this.getConnectionWithCookies(url);
        Document document = null;
        try {
            Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
            document = response.parse();
            Elements thirdLevelGroupTitleList = document.getElementsByClass("m_title_green");
            for (Element groupTitleEl : thirdLevelGroupTitleList) {
                String eleText = groupTitleEl.text();
                System.out.println("----L3-GROUP-" + eleText);
                Element nextElement = groupTitleEl.nextElementSibling();
                Elements thirdLevelLinkList = nextElement.getElementsByTag("a");
                for (Element diseaseLinkEl : thirdLevelLinkList) {
                    String thirdLevelDiseaseName = diseaseLinkEl.text();
                    String diseaseDetailPageUrl = diseaseLinkEl.absUrl("href");
                    System.out.println("------L3-" + thirdLevelDiseaseName + ":" + diseaseDetailPageUrl);
                    fourthLevelCrawler(categoryLevel1Name, categoryLevel2Name, thirdLevelDiseaseName, diseaseDetailPageUrl);
                }
            }
        } catch (IOException e) {
            logger.error(e.getStackTrace().toString());
            throw new RuntimeException(e);
        }
    }

    private void fourthLevelCrawler(String categoryLevel1Name, String categoryLevel2Name, String thirdLevelDiseaseName, String diseaseDetailPageUrl) {
        Disease diseaseEntity = new Disease();
        diseaseEntity.setCategoryLevel1Name(categoryLevel1Name);
        diseaseEntity.setCategoryLevel2Name(categoryLevel2Name);
        diseaseEntity.setCategoryLevel3Name(thirdLevelDiseaseName);
        System.out.println(diseaseEntity); // TODO 要存储的数据
    }

    private Connection getConnectionWithCookies(String url) {
        Connection connection = Jsoup.connect(url)
                .timeout(15000)
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .followRedirects(true);

        this.doAntiCrawlerBypass();

        // 使用 AntiCrawlerBypass 获取的 cookies
        if (cookieStr != null && !cookieStr.isEmpty()) {
            connection.header("Cookie", cookieStr);
        }

        // 使用 AntiCrawlerBypass 获取的 User-Agent
        if (userAgentStr != null && !userAgentStr.isEmpty()) {
            connection.header("User-Agent", userAgentStr);
        } else {
            connection.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36 Edg/148.0.0.0");
        }

        // 设置完整的浏览器请求头，降低被识别为爬虫的概率
        connection.header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7");
        connection.header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
        connection.header("Accept-Encoding", "gzip, deflate, br");
        connection.header("Connection", "keep-alive");
        connection.header("Upgrade-Insecure-Requests", "1");
        connection.header("Sec-Fetch-Dest", "document");
        connection.header("Sec-Fetch-Mode", "navigate");
        connection.header("Sec-Fetch-Site", "none");
        connection.header("Sec-Fetch-User", "?1");
        connection.header("sec-ch-ua", "\"Not/A)Brand\";v=\"8\", \"Chromium\";v=\"148\", \"Microsoft Edge\";v=\"148\"");
        connection.header("sec-ch-ua-mobile", "?0");
        connection.header("sec-ch-ua-platform", "\"Windows\"");
        connection.header("Referer", "https://www.haodf.com/");

        return connection;
    }

    private void doAntiCrawlerBypass() {
        if (cookieStr != null && !cookieStr.isEmpty()) {
            return;
        } else {
            try {
                //使用反爬绕过工具获取 cookies
                AntiCrawlerBypass bypass = new AntiCrawlerBypass()
                        .setCaptchaTimeout(120);  // 给足手动验证时间（秒）
                bypass.bypass("https://www.haodf.com/citiao/list-jibing-neike.html?from=zhishi");

                // 获取 cookies 和 User-Agent
                cookieStr = bypass.getCookieStr();
                userAgentStr = bypass.getUserAgent();

                // 关闭浏览器（cookies 已获取，不再需要）
                bypass.close();

                if (cookieStr == null || cookieStr.isEmpty()) {
                    System.err.println("未能获取到 Cookies，程序退出");
                    throw new RuntimeException("未能获取到 Cookies，程序退出");
                }
                System.out.println("cookieStr:" + cookieStr);
                System.out.println("userAgentStr:" + userAgentStr);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}