package cn.edu.neusoft.cs.dap.acquistion.local;

import cn.edu.neusoft.cs.dap.common.GlobalParameters;
import cn.edu.neusoft.cs.dap.storage.local.CSVDiseaseLocalWriter;
import cn.edu.neusoft.cs.dap.storage.local.ExcelDiseaseLocalWriter;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 本地疾病网站爬虫 — 3 级爬取 (科室 → 子科室 → 疾病详情)。
 */
public class LocalCrawler {

    private static final Logger log = LoggerFactory.getLogger(LocalCrawler.class);
    // 设置成 WSL 的 IP，不然 Java 的 DNS 解析 localhost 会失败
    private static final String BASE_URL = "http://172.31.181.105:3000";
    private static final int THREAD_POOL_SIZE = 100;
    private static final int POLITE_DELAY_MS = 0;

    private final LocalConnectionProvider connectionProvider = new LocalConnectionProvider();
    private final Queue<DiseaseLocal> diseaseQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private ExecutorService executor;

    /**
     * 爬取入口。
     */
    public void crawler() {
        executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        log.info("=== 开始爬取本地疾病网站 ===");

        try {
            // 第 1 级: 首页 → 科室列表
            Document homeDoc = fetchWithRetry(BASE_URL);
            if (homeDoc == null) {
                log.error("无法获取首页, 退出");
                return;
            }
            Elements catLinks = homeDoc.select("main a[href]");
            List<String[]> categories = new ArrayList<>();
            for (Element a : catLinks) {
                String href = a.attr("href");
                if (href == null || href.isEmpty()) continue;
                // 科室链接: 单段路径, 非 /disease/, 非 /
                if (!href.equals("/") && !href.startsWith("/disease/")
                        && href.indexOf('/', 1) == -1) {
                    String name = a.select("h2").first() != null
                            ? a.select("h2").first().text().trim()
                            : a.text().trim();
                    if (!name.isEmpty() && categories.stream().noneMatch(c -> c[0].equals(name))) {
                        categories.add(new String[]{name, href});
                        log.info("科室: {} -> {}", name, href);
                    }
                }
            }
            log.info("共发现 {} 个科室", categories.size());

            // 第 2 级: 科室页 → 子科室列表
            for (String[] cat : categories) {
                String catName = cat[0];
                String catUrl = BASE_URL + cat[1];

                Document catDoc = fetchWithRetry(catUrl);
                if (catDoc == null) {
                    log.warn("跳过科室: {}", catName);
                    continue;
                }

                Elements subLinks = catDoc.select("main a[href]");
                List<String[]> subcategories = new ArrayList<>();
                for (Element a : subLinks) {
                    String href = a.attr("href");
                    if (href == null || href.isEmpty()) continue;
                    // 子科室链接: 两段路径, 非 /disease/
                    if (!href.startsWith("/disease/") && href.indexOf('/', 1) != -1
                            && href.indexOf('/', href.indexOf('/', 1) + 1) == -1) {
                        String name = a.select("span.font-medium, span.text-blue-700").first() != null
                                ? a.select("span.font-medium, span.text-blue-700").first().text().trim()
                                : a.text().trim();
                        if (!name.isEmpty()) {
                            subcategories.add(new String[]{name, href});
                        }
                    }
                }
                log.info("  {}: {} 个子科室", catName, subcategories.size());

                // 第 3 级: 子科室页 → 疾病列表 → [线程池] 详情
                for (String[] sub : subcategories) {
                    String subName = sub[0];
                    String subUrl = BASE_URL + sub[1];

                    Document subDoc = fetchWithRetry(subUrl);
                    if (subDoc == null) {
                        log.warn("  跳过子科室: {}/{}", catName, subName);
                        continue;
                    }

                    Elements diseaseLinks = subDoc.select("main a[href^=\"/disease/\"]");
                    log.info("    {}/{}: {} 种疾病", catName, subName, diseaseLinks.size());

                    for (Element a : diseaseLinks) {
                        String diseaseName = a.select("span.text-blue-700").first() != null
                                ? a.select("span.text-blue-700").first().text().trim()
                                : a.text().trim();
                        String diseaseHref = a.attr("href");

                        executor.submit(() -> crawlDiseaseDetail(
                                catName, subName, diseaseName, diseaseHref));
                    }
                }
            }

        } catch (Exception e) {
            log.error("爬取出错", e);
        } finally {
            shutdownAndExport();
        }
    }

    /**
     * 爬取单个疾病详情 。
     */
    private void crawlDiseaseDetail(String catName, String subName,
                                     String diseaseName, String diseaseHref) {
        String diseaseUrl = BASE_URL + diseaseHref;
        int retries = 2;
        for (int attempt = 0; attempt < retries; attempt++) {
            try {
                Document doc = connectionProvider.getConnection(diseaseUrl).get();
                if (doc == null) continue;

                DiseaseLocal entity = new DiseaseLocal();
                entity.setId(String.valueOf(idCounter.incrementAndGet()));
                entity.setCategoryLevel1Name(catName);
                entity.setCategoryLevel2Name(subName);
                entity.setDiseaseSlug(diseaseHref.replace("/disease/", ""));

                LocalPageParser.populateDiseaseDetail(doc, entity);

                diseaseQueue.add(entity);
                log.info("{} | {} | {} | {}",
                        entity.getId(), catName, subName, entity.getDiseaseName());

                Thread.sleep(POLITE_DELAY_MS);
                return;

            } catch (Exception e) {
                log.warn("{} 详情第 {} 次失败: {}", diseaseName, attempt + 1, e.getMessage());
            }
        }
        log.error("{} 详情最终失败, 已重试 {} 次", diseaseName, retries);
    }

    /**
     * 带重试的页面获取。
     */
    private Document fetchWithRetry(String url) {
        for (int i = 0; i < 3; i++) {
            try {
                return connectionProvider.getConnection(url).get();
            } catch (Exception e) {
                log.warn("获取 {} 失败 (第 {} 次): {}", url, i + 1, e.getMessage());
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }
        return null;
    }

    /**
     * 关闭线程池并导出数据。
     */
    private void shutdownAndExport() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.MINUTES)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        List<DiseaseLocal> list = new ArrayList<>(diseaseQueue);
        log.info("=== 爬取完成, 共 {} 条记录 ===", list.size());

        if (list.isEmpty()) {
            log.warn("没有数据需要导出");
            return;
        }

        try {
            new ExcelDiseaseLocalWriter(DiseaseLocal.class, "disease_local.xlsx").write(list);
            new CSVDiseaseLocalWriter("disease_local.csv").write(list);
            log.info("导出完成: disease_local.xlsx, disease_local.csv");
        } catch (Exception e) {
            log.error("导出失败", e);
        }
    }

    public static void main(String[] args) {
        new LocalCrawler().crawler();
    }
}
