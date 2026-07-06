package cn.edu.neusoft.cs.dap.controller;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfJsoupCrawler;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseTransformer;
import cn.edu.neusoft.cs.dap.visualization.common.ChartBuilder;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 好大夫在线 —— REST API 控制器。
 */
@RestController
@RequestMapping("/api/haodf")
public class HaodfApiController {

    private final ThreadPoolTaskExecutor executor;

    private final Map<Integer, byte[]> chartCache = new ConcurrentHashMap<>();

    private final Map<String, String> crawlStatus = new ConcurrentHashMap<>();

    public HaodfApiController(ThreadPoolTaskExecutor executor) {
        this.executor = executor;
    }

    // ---------- 统计数据 ----------

    @GetMapping("/statistics")
    public Map<String, Object> getStatistics() {
        HaodfDiseaseCalculator calc = new HaodfDiseaseCalculator();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("level1", calc.countDiseaseByLevel1());
        result.put("level2", calc.countDiseaseByLevel2());
        result.put("smoking", calc.countDiseaseBySmoking());
        result.put("drinking", calc.countDiseaseByDrinking());
        result.put("exercise", calc.countDiseaseByExercise());
        result.put("death", calc.countPossibleDeath());
        return result;
    }

    // ---------- 图表 PNG ----------

    @GetMapping("/chart/{index}")
    public ResponseEntity<byte[]> getChart(@PathVariable int index) throws IOException {
        if (index < 0 || index > 5) {
            return ResponseEntity.badRequest().build();
        }

        byte[] png = chartCache.computeIfAbsent(index, this::generateChart);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    private byte[] generateChart(int index) {
        HaodfDiseaseCalculator calc = new HaodfDiseaseCalculator();
        JFreeChart chart = switch (index) {
            case 0 -> ChartBuilder.createBarChart(
                    "疾病大类-疾病数量分析 top5", "疾病大类", "数量", calc.countDiseaseByLevel1());
            case 1 -> ChartBuilder.createBarChart(
                    "疾病中类-疾病数量分析 top5", "疾病中类", "数量", calc.countDiseaseByLevel2());
            case 2 -> ChartBuilder.createRingChart(
                    "可能导致死亡的疾病统计", calc.countPossibleDeath());
            case 3 -> ChartBuilder.createPieChart(
                    "饮酒与疾病的关系", calc.countDiseaseByDrinking());
            case 4 -> ChartBuilder.createPieChart(
                    "吸烟与疾病的关系", calc.countDiseaseBySmoking());
            case 5 -> ChartBuilder.createRingChart(
                    "运动可预防的疾病数量分析", calc.countDiseaseByExercise());
            default -> throw new IllegalArgumentException("Invalid chart index: " + index);
        };

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(out, chart, 800, 600);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate chart PNG", e);
        }
    }

    // ---------- 爬虫 ----------

    @PostMapping("/crawl")
    public Map<String, String> startCrawl() {
        String taskId = UUID.randomUUID().toString();
        crawlStatus.put(taskId, "RUNNING");

        CompletableFuture.runAsync(() -> {
            try {
                HaodfJsoupCrawler crawler = new HaodfJsoupCrawler();
                crawler.crawler();
                crawlStatus.put(taskId, "COMPLETED");
            } catch (Exception e) {
                crawlStatus.put(taskId, "FAILED: " + e.getMessage());
            }
        }, executor);

        return Map.of("taskId", taskId, "status", "RUNNING");
    }

    @GetMapping("/crawl/{taskId}")
    public Map<String, String> getCrawlStatus(@PathVariable String taskId) {
        String status = crawlStatus.getOrDefault(taskId, "NOT_FOUND");
        return Map.of("taskId", taskId, "status", status);
    }

    // ---------- 数据预处理 ----------

    @PostMapping("/transform")
    public Map<String, String> transform() {
        try {
            HaodfDiseaseTransformer transformer = new HaodfDiseaseTransformer();
            transformer.transform();
            chartCache.clear();
            return Map.of("status", "COMPLETED", "message", "数据清洗转换完成");
        } catch (Exception e) {
            return Map.of("status", "FAILED", "message", e.getMessage());
        }
    }
}
