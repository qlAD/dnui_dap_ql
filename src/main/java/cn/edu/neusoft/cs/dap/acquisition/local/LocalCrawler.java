package cn.edu.neusoft.cs.dap.acquisition.local;

import cn.edu.neusoft.cs.dap.storage.local.LocalCSVDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.local.LocalExcelDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.local.LocalSqliteDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.local.StorageFactory;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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

    private static final String BASE_URL = "http://127.0.0.1:3000";
    private static final int THREAD_POOL_SIZE = 100;
    private static final int POLITE_DELAY_MS = 0;

    private final LocalConnectionProvider connectionProvider;
    private final Queue<LocalDisease> diseaseQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private final StorageFactory storageFactory;
    private ExecutorService executor;

    public LocalCrawler() {
        this(null, null);
    }

    public LocalCrawler(StorageFactory storageFactory) {
        this(storageFactory, null);
    }

    public LocalCrawler(StorageFactory storageFactory, String userAgent) {
        this.storageFactory = storageFactory;
        this.connectionProvider = new LocalConnectionProvider(userAgent);
    }

    /**
     * 爬取入口 — 串联 3 级爬取。
     */
    public void crawler() {
        log.info("=== Selenium 自动登录 ===");
        LocalLoginHandler loginHandler = new LocalLoginHandler();
        try {
            String username = "crawler_" + UUID.randomUUID().toString().substring(0, 6);
            String password = "crawl123456";

            if (!loginHandler.ensureLogin(username, password)) {
                log.error("Selenium 登录失败，无法继续爬取");
                return;
            }
            connectionProvider.setJwtCookie(loginHandler.getJwtCookie());
        } finally {
            loginHandler.close();
        }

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
        String pageUrl = subUrl;
        int pageNum = 1;

        while (pageUrl != null) {
            log.info("    {}/{} 第 {} 页: {}", catName, subName, pageNum, pageUrl);

            Document subDoc = fetchWithRetry(pageUrl);
            if (subDoc == null) {
                log.warn("  跳过: {}/{} 第 {} 页获取失败", catName, subName, pageNum);
                break;
            }

            Elements diseaseLinks = subDoc.select("main a[href^=\"/disease/\"]");
            log.info("    {}/{} 第 {} 页: {} 种疾病", catName, subName, pageNum, diseaseLinks.size());

            if (diseaseLinks.isEmpty()) {
                break;
            }

            for (Element a : diseaseLinks) {
                String diseaseName = a.text().trim();
                String diseaseHref = a.attr("href");

                executor.submit(() -> crawlDiseaseDetail(
                        catName, subName, diseaseName, diseaseHref));
            }

            String nextUrl = findNextPageUrl(subDoc, subUrl);
            if (nextUrl == null || nextUrl.equals(pageUrl)) {
                break;
            }
            pageUrl = nextUrl;
            pageNum++;
        }
    }

    /**
     * 从分页导航中提取"下一页"链接。
     *
     * @param doc     当前页面 Document
     * @param baseUrl 基础子科室 URL（用于构建完整 URL）
     * @return 下一页完整 URL，若已是最后一页则返回 null
     */
    private String findNextPageUrl(Document doc, String baseUrl) {
        Elements navLinks = doc.select("nav a[href]");
        for (Element a : navLinks) {
            if (a.text().trim().equals("下一页")) {
                String href = a.attr("href");
                if (href.startsWith("/")) {
                    return BASE_URL + href;
                } else if (href.startsWith("?")) {
                    String base = baseUrl;
                    if (base.contains("?")) {
                        base = base.substring(0, base.indexOf("?"));
                    }
                    return base + href;
                }
            }
        }
        return null;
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

                LocalDisease entity = new LocalDisease();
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

        List<LocalDisease> list = new ArrayList<>(diseaseQueue);
        log.info("=== 爬取完成, 共 {} 条记录 ===", list.size());

        if (list.isEmpty()) {
            log.warn("没有数据需要导出");
            return;
        }

        try {
            if (storageFactory != null) {
                storageFactory.write(list);
            } else {
                new LocalExcelDiseaseWriter(LocalDisease.class, "local_disease.xlsx").write(list);
                new LocalCSVDiseaseWriter("local_disease.csv").write(list);
                new LocalSqliteDiseaseWriter().write(list);
                log.info("导出完成: local_disease.xlsx, local_disease.csv, local_disease.db");
            }
        } catch (Exception e) {
            log.error("导出失败", e);
        }
    }

    public static void main(String[] args) {
        new LocalCrawler().crawler();
    }
}
