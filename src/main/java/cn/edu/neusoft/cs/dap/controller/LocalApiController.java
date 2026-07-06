package cn.edu.neusoft.cs.dap.controller;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalCrawler;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalCSVDiseaseReader;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseReader;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseTransformer;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalExcelDiseaseReader;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalSqliteDiseaseReader;
import cn.edu.neusoft.cs.dap.storage.local.StorageFactory;
import cn.edu.neusoft.cs.dap.visualization.common.ChartBuilder;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.springframework.beans.factory.annotation.Value;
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
 * 疾病百科 —— REST API 控制器。
 */
@RestController
@RequestMapping("/api/local")
public class LocalApiController {

    private final ThreadPoolTaskExecutor executor;
    private final StorageFactory storageFactory;

    @Value("${preprocessing.mode:memory}")
    private String preprocessingMode;

    @Value("${crawler.user-agent:#{null}}")
    private String crawlerUserAgent;

    private final Map<Integer, byte[]> chartCache = new ConcurrentHashMap<>();
    private final Map<String, String> crawlStatus = new ConcurrentHashMap<>();

    public LocalApiController(ThreadPoolTaskExecutor executor, StorageFactory storageFactory) {
        this.executor = executor;
        this.storageFactory = storageFactory;
    }

    @GetMapping("/statistics")
    public Map<String, Object> getStatistics() {
        LocalDiseaseCalculator calc = createCalculator();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("department", calc.countByDepartment());
        result.put("subDepartment", calc.countBySubDepartmentProportion());
        result.put("symptom", calc.countBySymptomKeyword());
        result.put("cureWay", calc.countByCureWayProportion());
        result.put("yibao", calc.countByYibaoStatusProportion());
        result.put("curedProb", calc.countByCuredProbRange());
        return result;
    }

    @GetMapping("/chart/{index}")
    public ResponseEntity<byte[]> getChart(@PathVariable int index) throws IOException {
        if (index < 0 || index > 5) {
            return ResponseEntity.badRequest().build();
        }
        byte[] png = chartCache.computeIfAbsent(index, this::generateChart);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    private byte[] generateChart(int index) {
        LocalDiseaseCalculator calc = createCalculator();
        JFreeChart chart = switch (index) {
            case 0 -> ChartBuilder.createBarChart(
                    "按科室统计疾病数量", "科室", "数量", calc.countByDepartment());
            case 1 -> ChartBuilder.createRingChart(
                    "按子科室统计疾病数量占比", calc.countBySubDepartmentProportion());
            case 2 -> ChartBuilder.createBarChart(
                    "症状关键词出现频次 Top30", "症状关键词", "频次", calc.countBySymptomKeyword());
            case 3 -> ChartBuilder.createPieChart(
                    "按治疗方式统计疾病数量占比", calc.countByCureWayProportion());
            case 4 -> ChartBuilder.createPieChart(
                    "按医保状态统计疾病数量占比", calc.countByYibaoStatusProportion());
            case 5 -> ChartBuilder.createLineChart(
                    "治愈概率区间疾病数量分布", "治愈概率区间", "数量", calc.countByCuredProbRange());
            default -> throw new IllegalArgumentException("Invalid chart index: " + index);
        };
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(out, chart, 800, 600);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate chart PNG", e);
        }
    }

    /**
     * 根据配置创建对应的计算器。
     */
    private LocalDiseaseCalculator createCalculator() {
        LocalDiseaseReader reader = switch (preprocessingMode.toLowerCase()) {
            case "sql", "sqlite" -> new LocalSqliteDiseaseReader();
            case "csv" -> new LocalCSVDiseaseReader();
            default -> new LocalExcelDiseaseReader();
        };
        return new LocalDiseaseCalculator(reader);
    }

    @PostMapping("/crawl")
    public Map<String, String> startCrawl() {
        String taskId = UUID.randomUUID().toString();
        crawlStatus.put(taskId, "RUNNING");
        CompletableFuture.runAsync(() -> {
            try {
                new LocalCrawler(storageFactory, crawlerUserAgent).crawler();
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

    @PostMapping("/transform")
    public Map<String, String> transform() {
        try {
            new LocalDiseaseTransformer().transform();
            chartCache.clear();
            return Map.of("status", "COMPLETED", "message", "数据清洗转换完成");
        } catch (Exception e) {
            return Map.of("status", "FAILED", "message", e.getMessage());
        }
    }
}
