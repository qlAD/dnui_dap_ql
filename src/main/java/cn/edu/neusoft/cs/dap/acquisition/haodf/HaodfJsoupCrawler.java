package cn.edu.neusoft.cs.dap.acquisition.haodf;

import cn.edu.neusoft.cs.common.GlobalParameters;
import cn.edu.neusoft.cs.dap.storage.haodf.HaodfCSVDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.haodf.HaodfExcelDiseaseWriter;
import org.jsoup.Connection;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 好大夫在线疾病数据爬虫，职责：编排爬取流程、管理线程池和结果队列。
 * 1、网络连接委托给 HaodfConnectionProvider，
 * 2、HTML 解析委托给 HaodfPageParser，
 * 3、数据导出委托给 HaodfExcelDiseaseWriter / HaodfCSVDiseaseWriter。
 */
public class HaodfJsoupCrawler {

    private static final Logger logger = LoggerFactory.getLogger(HaodfJsoupCrawler.class);

    private static final int THREAD_POOL_SIZE = 20;

    private final HaodfConnectionProvider connectionProvider = new HaodfConnectionProvider();
    private final Queue<HaodfDisease> diseaseQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private ExecutorService executor;

    public static void main(String[] args) {
        System.out.println("========== 程序开始运行 ==========");
        try {
            HaodfJsoupCrawler crawler = new HaodfJsoupCrawler();
            crawler.crawler();
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("========== 程序运行结束 ==========");
    }

    /**
     * 爬取入口：启动线程池 → 一级分类 → 等待完成 → 导出 Excel。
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
        // 导出到 Excel 和 CSV
        ArrayList<HaodfDisease> snapshot = new ArrayList<>(diseaseQueue);
        if (snapshot.isEmpty()) {
            System.out.println("没有爬取到任何疾病数据，跳过导出");
            return;
        }
        System.out.println("Excel 导出路径: " + GlobalParameters.resolveOutputFile("haodf_disease.xlsx"));
        System.out.println("CSV 导出路径:  " + GlobalParameters.resolveOutputFile("haodf_disease.csv"));
        new HaodfExcelDiseaseWriter(HaodfDisease.class, "haodf_disease.xlsx").write(snapshot);
        new HaodfCSVDiseaseWriter("haodf_disease.csv").write(snapshot);
        System.out.println("已导出 " + snapshot.size() + " 条疾病数据");
    }

    /**
     * 一级分类爬取（内科、外科、妇产科等大科室）。
     * 页面结构：class="kstl" 的 div 内包含 &lt;a&gt; 链接，
     * 链接文字为一级分类名称，href 指向二级分类页面。
     */
    private void firstLevelCrawler() {
        String url = "https://www.haodf.com/citiao/list-jibing-neike.html";
        Connection connect = connectionProvider.getConnectionWithCookies(url);
        try {
            Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
            int code = response.statusCode();
            String body = response.body();

            if (HaodfPageParser.isAntiCrawlerBlock(body)) {
                logger.warn("检测到反爬验证码！HTTP状态码: {}", code);
                logger.warn("Cookies 可能已失效，请重新运行程序获取新的 Cookies");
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
        url = HaodfPageParser.resolveUrl(url);
        Connection connect = connectionProvider.getConnectionWithCookies(url);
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
        url = HaodfPageParser.resolveUrl(url);
        Connection connect = connectionProvider.getConnectionWithCookies(url);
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

    /**
     * 四级：请求疾病介绍页，解析详情字段，加入结果队列。
     */
    private void fourthLevelCrawler(String categoryLevel1Name, String categoryLevel2Name,
                                    String categoryLevel3Name, String diseaseName, String diseaseDetailPageUrl) {
        String jieshaoUrl = HaodfPageParser.toJieshaoUrl(diseaseDetailPageUrl);

        HaodfDisease diseaseEntity = new HaodfDisease();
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
                Connection connect = connectionProvider.getConnectionWithCookies(jieshaoUrl);
                Connection.Response response = connect.method(Connection.Method.GET).ignoreContentType(true).execute();
                int code = response.statusCode();
                String body = response.body();

                if (code == 200 && !HaodfPageParser.isAntiCrawlerBlock(body)) {
                    Document document = response.parse();
                    HaodfPageParser.populateDiseaseDetail(document, diseaseEntity);
                    parsed = true;
                } else {
                    if (attempt == 0 && connectionProvider.refreshCookiesIfNeeded(body)) {
                        logger.info("Cookie 已刷新，重试介绍页: {}", jieshaoUrl);
                        continue;
                    }
                    logger.warn("介绍页抓取失败(状态码{})，仅保留基本信息: {}", code, jieshaoUrl);
                }
            } catch (IOException e) {
                if (attempt == 0) {
                    logger.warn("介绍页请求异常，尝试刷新 Cookie 重试: {}", jieshaoUrl, e);
                    if (connectionProvider.refreshCookiesIfNeeded(null)) {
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
}
