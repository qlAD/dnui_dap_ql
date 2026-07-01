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
     * 爬取入口 — 串联 3 级爬取。
     */
    public void crawler() {
        executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        log.info("=== 开始爬取本地疾病网站 ===");

        try {
            // 第 1 级: 首页 → 科室列表
            List<String[]> categories = crawlCategories();
            if (categories.isEmpty()) {
                log.warn("未发现任何科室, 退出");
                return;
            }
            log.info("共发现 {} 个科室", categories.size());

            // 第 2 级: 科室页 → 子科室列表
            for (String[] cat : categories) {
                String catName = cat[0];
                String catUrl = BASE_URL + cat[1];

                List<String[]> subcategories = crawlSubCategories(catUrl);
                if (subcategories.isEmpty()) {
                    log.info("  {}: 无子科室", catName);
                    continue;
                }
                log.info("  {}: {} 个子科室", catName, subcategories.size());

                // 第 3 级: 子科室页 → 疾病详情
                for (String[] sub : subcategories) {
                    String subName = sub[0];
                    String subUrl = BASE_URL + sub[1];

                    crawlDiseaseList(catName, subName, subUrl);
                }
            }

        } catch (Exception e) {
            log.error("爬取出错", e);
        } finally {
            shutdownAndExport();
        }
    }

    /**
     * 第 1 级 — 从首页提取科室链接。
     *
     * @return 科室列表, 每个元素为 [名称, href]
     */
    private List<String[]> crawlCategories() {
        List<String[]> categories = new ArrayList<>();

        Document homeDoc = fetchWithRetry(BASE_URL);
        if (homeDoc == null) {
            log.error("无法获取首页");
            return categories;
        }

        Elements catLinks = homeDoc.select("main a[href]");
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
        return categories;
    }

    /**
     * 第 2 级 — 从科室页提取子科室链接。
     *
     * @param catUrl 科室页完整 URL
     * @return 子科室列表, 每个元素为 [名称, href]
     */
    private List<String[]> crawlSubCategories(String catUrl) {
        List<String[]> subcategories = new ArrayList<>();

        Document catDoc = fetchWithRetry(catUrl);
        if (catDoc == null) {
            log.warn("获取科室页失败: {}", catUrl);
            return subcategories;
        }

        Elements subLinks = catDoc.select("main a[href]");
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
        return subcategories;
    }

    /**
     * 第 3 级 — 从子科室页提取疾病链接并提交到线程池爬取详情。
     *
     * @param catName 科室名称
     * @param subName 子科室名称
     * @param subUrl  子科室页完整 URL
     */
    private void crawlDiseaseList(String catName, String subName, String subUrl) {
        Document subDoc = fetchWithRetry(subUrl);
        if (subDoc == null) {
            log.warn("  跳过子科室: {}/{}", catName, subName);
            return;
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
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {
                }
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
