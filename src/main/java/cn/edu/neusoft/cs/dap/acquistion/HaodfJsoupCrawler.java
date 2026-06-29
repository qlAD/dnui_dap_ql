package cn.edu.neusoft.cs.dap.acquistion;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import org.apache.poi.ss.usermodel.Workbook;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class HaodfJsoupCrawler {
    private final static Logger logger = LoggerFactory.getLogger(HaodfJsoupCrawler.class);
    private static String cookieStr = null;
    private static String userAgentStr = null;

    // 疾病详情的并发线程数
    private static final int THREAD_POOL_SIZE = 20;

    private final Queue<Disease> diseaseQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private ExecutorService executor;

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
        executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        try {
            firstLevelCrawler();
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(2, TimeUnit.HOURS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        exportToExcel();
    }

    /**
     * 一级分类爬取（内科、外科、妇产科等大科室）。
     * 页面结构：class="kstl" 的 div 内包含 &lt;a&gt; 链接，
     * 链接文字为一级分类名称，href 指向二级分类页面。
     */
    private void firstLevelCrawler() {
        String url = "https://www.haodf.com/citiao/list-jibing-neike.html";
        Connection connect = this.getConnectionWithCookies(url);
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

            for (Element element : response.parse().getElementsByClass("kstl")) {
                Element firstLink = element.getElementsByTag("a").first();
                if (firstLink == null) {
                    logger.warn("一级分类元素中未找到链接，跳过: {}", element.text());
                    continue;
                }
                secondLevelCrawler(firstLink.text(), firstLink.absUrl("href"));
            }
        } catch (IOException e) {
            logger.error("一级分类页面请求异常", e);
            throw new RuntimeException("一级页面请求失败", e);
        }
    }

    /**
     * 二级分类爬取（呼吸内科、消化内科等子科室）。
     * 页面结构：class="ksbd" 的 div 内包含多个 &lt;a&gt; 链接，
     * 链接文字为二级分类名称，href 指向三级分类页面。
     */
    private void secondLevelCrawler(String categoryLevel1Name, String url) {
        if (!url.startsWith("https")) {
            url = "https://www.haodf.com" + url;
        }
        Connection connect = this.getConnectionWithCookies(url);
        try {
            Connection.Response response = connect.method(Connection.Method.GET)
                    .ignoreContentType(true)
                    .execute();
            for (Element element : response.parse().getElementsByClass("ksbd")) {
                for (Element link : element.getElementsByTag("a")) {
                    thirdLevelCrawler(categoryLevel1Name, link.text(), link.absUrl("href"));
                }
            }
        } catch (IOException e) {
            logger.error("爬取二级分类[{}]页面异常", categoryLevel1Name, e);
            throw new RuntimeException("二级页面请求失败", e);
        }
    }

    /**
     * 三级分类及疾病列表爬取。
     * 页面结构：class="m_title_green" 的元素为三级分类标题（如"急诊科其他疾病"），
     * 标题的下一个兄弟元素（nextElementSibling）内包含多个 &lt;a&gt; 链接，
     * 每个链接文字为疾病名称，href 指向疾病详情页。
     * 三级分类标题内部可能包含 &lt;a&gt; 标签，需 clone 后移除再提取纯文本。
     */
    private void thirdLevelCrawler(String categoryLevel1Name, String categoryLevel2Name, String url) {
        if (!url.startsWith("https")) {
            url = "https://www.haodf.com" + url;
        }
        Connection connect = this.getConnectionWithCookies(url);
        try {
            Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
            for (Element groupTitleEl : response.parse().getElementsByClass("m_title_green")) {
                Element titleEl = groupTitleEl.clone();
                titleEl.getElementsByTag("a").remove();
                String titleText = titleEl.text().trim();
                String categoryLevel3Name = titleText.isEmpty() ? groupTitleEl.attr("id") : titleText;
                if (categoryLevel3Name.contains("检查及手术")) {
                    continue;
                }
                Element nextElement = groupTitleEl.nextElementSibling();
                if (nextElement == null) {
                    continue;
                }
                for (Element diseaseLinkEl : nextElement.getElementsByTag("a")) {
                    String diseaseName = diseaseLinkEl.text();
                    String diseaseDetailPageUrl = diseaseLinkEl.absUrl("href");
                    executor.submit(() -> fourthLevelCrawler(categoryLevel1Name, categoryLevel2Name,
                            categoryLevel3Name, diseaseName, diseaseDetailPageUrl));
                }
            }
        } catch (IOException e) {
            logger.error("爬取三级分类[{} > {}]页面异常", categoryLevel1Name, categoryLevel2Name, e);
            throw new RuntimeException("三级页面请求失败", e);
        }
    }

    private void fourthLevelCrawler(String categoryLevel1Name, String categoryLevel2Name,
            String categoryLevel3Name, String diseaseName, String diseaseDetailPageUrl) {
        String jieshaoUrl = toJieshaoUrl(diseaseDetailPageUrl);

        Disease diseaseEntity = new Disease();
        diseaseEntity.setId(String.valueOf(idCounter.incrementAndGet()));
        diseaseEntity.setCategoryLevel1Name(categoryLevel1Name);
        diseaseEntity.setCategoryLevel2Name(categoryLevel2Name);
        diseaseEntity.setCategoryLevel3Name(categoryLevel3Name);
        diseaseEntity.setDiseaseName(diseaseName);
        diseaseEntity.setDiseaseUrl(jieshaoUrl);

        // 抓取介绍页补充详情字段
        boolean parsed = false;
        for (int attempt = 0; attempt < 2 && !parsed; attempt++) {
            try {
                Connection connect = this.getConnectionWithCookies(jieshaoUrl);
                Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
                int code = response.statusCode();
                String body = response.body();

                if (code == 200 && !body.contains("captcha") && !body.contains("antwaf") && !body.contains("disposeAction")) {
                    Document document = response.parse();

                    // 介绍页标题作为疾病名称
                    Element titleEl = document.selectFirst("h1.i-t-title");
                    if (titleEl != null && !titleEl.text().trim().isEmpty()) {
                        diseaseEntity.setDiseaseName(titleEl.text().trim());
                    }

                    // 按 data-key 映射到实体字段
                    for (Element contentEl : document.select("div.l-content")) {
                        String key = contentEl.attr("data-key");
                        Element textEl = contentEl.selectFirst("div.l-c-text");
                        if (textEl == null) {
                            continue;
                        }
                        String text = extractText(textEl);
                        switch (key) {
                            case "介绍":      diseaseEntity.setIntr(text); break;
                            case "发病原因":   diseaseEntity.setEtiology(text); break;
                            case "症状表现":   diseaseEntity.setSymptoms(text); break;
                            case "如何预防":   diseaseEntity.setPreventiveMeasures(text); break;
                            case "检查":      diseaseEntity.setDiagnosticTests(text); break;
                            case "治疗方式":   diseaseEntity.setTreatmentMethods(text); break;
                            case "营养与饮食": diseaseEntity.setNutritionAndDiet(text); break;
                            case "注意事项":   diseaseEntity.setPrecautions(text); break;
                            case "康复锻炼":   diseaseEntity.setRehabilitationExercises(text); break;
                            case "预后":      diseaseEntity.setPrognosis(text); break;
                            case "学术/新进展": diseaseEntity.setResearchAndAdvancements(text); break;
                            default: break;
                        }
                    }
                    parsed = true;
                } else {
                    if (attempt == 0 && refreshCookiesIfNeeded(body)) {
                        logger.info("Cookie 已刷新，重试介绍页: {}", jieshaoUrl);
                        continue;
                    }
                    logger.warn("介绍页抓取失败(状态码{})，仅保留基本信息: {}", code, jieshaoUrl);
                }
            } catch (IOException e) {
                if (attempt == 0) {
                    logger.warn("介绍页请求异常，尝试刷新 Cookie 重试: {}", jieshaoUrl, e);
                    if (refreshCookiesIfNeeded(null)) {
                        continue;
                    }
                }
                logger.warn("介绍页请求异常，仅保留基本信息: {}", jieshaoUrl, e);
            }
        }

        diseaseQueue.add(diseaseEntity);

        System.out.printf("%s | %s > %s > %s | %s | %s%n",
                diseaseEntity.getId(), categoryLevel1Name, categoryLevel2Name,
                categoryLevel3Name, diseaseEntity.getDiseaseName(), jieshaoUrl);

        // 礼貌延迟降低对目标服务器的压力
        try {
            Thread.sleep(400);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private String extractText(Element el) {
        Element clone = el.clone();
        clone.select("p, li, h1, h2, h3, h4, h5, h6, br").after("");
        String text = clone.text();
        return text.replace("", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }

    private void exportToExcel() {
        List<Disease> snapshot = new ArrayList<>(diseaseQueue);
        if (snapshot.isEmpty()) {
            System.out.println("没有爬取到任何疾病数据，跳过 Excel 导出");
            return;
        }
        int totalCount = snapshot.size();
        String fileName = "好大夫疾病四级分类数据.xlsx";
        Workbook workbook = ExcelExportUtil.exportExcel(
                new ExportParams("好大夫疾病数据", "疾病"), Disease.class, snapshot);
        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            workbook.write(fos);
            System.out.println("已导出 " + totalCount + " 条疾病数据到: " + fileName);
        } catch (IOException e) {
            logger.error("Excel 导出失败", e);
        }
    }

    private String toJieshaoUrl(String listUrl) {
        String u = listUrl.split("\\?")[0];
        if (u.endsWith("/jieshao.html")) {
            return u;
        }
        if (u.endsWith("/tuijian-doctor.html")) {
            return u.substring(0, u.length() - "/tuijian-doctor.html".length()) + "/jieshao.html";
        }
        if (u.endsWith(".html")) {
            return u.substring(0, u.length() - ".html".length()) + "/jieshao.html";
        }
        return u + "/jieshao.html";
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

    private synchronized void doAntiCrawlerBypass() {
        if (cookieStr != null && !cookieStr.isEmpty()) {
            return;
        }
        AntiCrawlerBypass bypass = null;
        try {
            // 使用反爬绕过工具获取 cookies
            bypass = new AntiCrawlerBypass()
                    .setCaptchaTimeout(120);  // 给足手动验证时间（秒）
            bypass.bypass("https://www.haodf.com/citiao/list-jibing-neike.html?from=zhishi");

            // 获取 cookies 和 User-Agent
            cookieStr = bypass.getCookieStr();
            userAgentStr = bypass.getUserAgent();

            if (cookieStr == null || cookieStr.isEmpty()) {
                throw new RuntimeException("未能获取到 Cookies，请检查浏览器和网络后重试");
            }
            System.out.println("cookieStr:" + cookieStr);
            System.out.println("userAgentStr:" + userAgentStr);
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

    private synchronized boolean refreshCookiesIfNeeded(String body) {
        if (body != null && (body.contains("captcha") || body.contains("antwaf") || body.contains("disposeAction"))) {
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
}