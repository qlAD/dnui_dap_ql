package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 本地疾病数据统计分析器：按科室/子科室/症状/治疗方式/医保状态/治愈概率六维度统计。
 */
public class LocalDiseaseCalculator {
    private static final Logger log = LoggerFactory.getLogger(LocalDiseaseCalculator.class);
    private static List<LocalDisease> diseaseList = null;

    /**
     * 分隔符：中文分号、英文分号
     */
    private static final String SEPARATOR = "[；;]";

    /**
     * 使用默认数据源（Excel）创建计算器。
     */
    public LocalDiseaseCalculator() {
        this(new LocalExcelDiseaseReader());
    }

    /**
     * 使用指定 Reader 创建计算器。
     */
    public LocalDiseaseCalculator(LocalDiseaseReader reader) {
        this.diseaseList = reader.read(new HashMap<>());
    }

    public static void main(String[] args) {
        LocalSqliteDiseaseReader reader = new LocalSqliteDiseaseReader();
        LocalDiseaseCalculator calculator = new LocalDiseaseCalculator(reader);

        log.info("========== 1. 按科室统计疾病数量（柱状图）==========");
        Map<String, Long> dept = calculator.countByDepartment();
        printMapLong(dept);

        log.info("========== 2. 按子科室统计疾病数量占比（饼图）==========");
        Map<String, Double> subDept = calculator.countBySubDepartmentProportion();
        printMapDouble(subDept);

        log.info("========== 3. 按症状关键词统计出现频次（柱状图）==========");
        Map<String, Long> symptom = calculator.countBySymptomKeyword();
        printMapLong(symptom);

        log.info("========== 4. 按治疗方式统计疾病数量占比（饼图）==========");
        Map<String, Double> cureWay = calculator.countByCureWayProportion();
        printMapDouble(cureWay);

        log.info("========== 5. 按医保状态统计疾病数量占比（饼图）==========");
        Map<String, Double> yibao = calculator.countByYibaoStatusProportion();
        printMapDouble(yibao);

        log.info("========== 6. 按治愈概率区间统计疾病数量分布（柱状图）==========");
        Map<String, Long> curedProb = calculator.countByCuredProbRange();
        printMapLong(curedProb);
    }

    /**
     * 按一级科室分组计数，降序排列（用于柱状图）。
     */
    public Map<String, Long> countByDepartment() {
        return diseaseList.stream()
                .collect(Collectors.groupingBy(
                        d -> nullToEmpty(d.getCategoryLevel1Name()),
                        Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    /**
     * 按二级子科室分组计数，返回占比百分比（用于饼图）。
     */
    public Map<String, Double> countBySubDepartmentProportion() {
        Map<String, Long> countMap = diseaseList.stream()
                .collect(Collectors.groupingBy(
                        d -> nullToEmpty(d.getCategoryLevel2Name()),
                        Collectors.counting()
                ));

        long total = countMap.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) return new LinkedHashMap<>();

        return toProportionMap(countMap, total);
    }

    /**
     * 拆分症状字段（分号分隔），统计每个关键词的出现频次，降序排列（用于柱状图）。
     */
    public Map<String, Long> countBySymptomKeyword() {
        Map<String, Long> keywordCount = new HashMap<>();
        for (LocalDisease d : diseaseList) {
            String symptom = d.getSymptom();
            if (symptom == null || symptom.trim().isEmpty()) continue;
            for (String keyword : symptom.split(SEPARATOR)) {
                String trimmed = keyword.trim();
                if (!trimmed.isEmpty()) {
                    keywordCount.merge(trimmed, 1L, Long::sum);
                }
            }
        }
        return sortByValueDesc(keywordCount).entrySet().stream()
                .limit(30)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    /**
     * 拆分治疗方式字段（分号分隔），统计每种方式占比百分比（用于饼图）。
     */
    public Map<String, Double> countByCureWayProportion() {
        Map<String, Long> countMap = new HashMap<>();
        for (LocalDisease d : diseaseList) {
            String cureWay = d.getCureWay();
            if (cureWay == null || cureWay.trim().isEmpty()) continue;
            for (String way : cureWay.split(SEPARATOR)) {
                String trimmed = way.trim();
                if (!trimmed.isEmpty()) {
                    countMap.merge(trimmed, 1L, Long::sum);
                }
            }
        }
        long total = countMap.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) return new LinkedHashMap<>();

        return toProportionMap(countMap, total).entrySet().stream()
                .limit(30)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    /**
     * 按医保状态分组，返回占比百分比（用于饼图）。
     */
    public Map<String, Double> countByYibaoStatusProportion() {
        Map<String, Long> countMap = diseaseList.stream()
                .collect(Collectors.groupingBy(
                        d -> nullToEmpty(d.getYibaoStatus()),
                        Collectors.counting()
                ));

        long total = countMap.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) return new LinkedHashMap<>();

        return toProportionMap(countMap, total);
    }

    /**
     * 按治愈概率区间分组计数（用于柱状图）。
     * 区间：0-20%, 20-40%, 40-60%, 60-80%, 80-100%
     */
    public Map<String, Long> countByCuredProbRange() {
        String[] ranges = {"0-20%", "20-40%", "40-60%", "60-80%", "80-100%"};
        Map<String, Long> result = new LinkedHashMap<>();
        for (String range : ranges) {
            result.put(range, 0L);
        }
        result.put("未知", 0L);

        for (LocalDisease d : diseaseList) {
            double prob = parseCuredProb(d.getCuredProb());
            if (prob < 0) {
                result.merge("未知", 1L, Long::sum);
            } else if (prob < 20) {
                result.merge("0-20%", 1L, Long::sum);
            } else if (prob < 40) {
                result.merge("20-40%", 1L, Long::sum);
            } else if (prob < 60) {
                result.merge("40-60%", 1L, Long::sum);
            } else if (prob < 80) {
                result.merge("60-80%", 1L, Long::sum);
            } else {
                result.merge("80-100%", 1L, Long::sum);
            }
        }
        return result;
    }

    /**
     * 解析治愈概率字符串，返回百分比数值（0-100），无法解析返回 -1。
     * 支持格式："85%", "40%-60%", "40%～60%"
     */
    private static double parseCuredProb(String prob) {
        if (prob == null || prob.trim().isEmpty()) return -1;
        String cleaned = prob.trim().replace("%", "").replace("～", "-");
        if (cleaned.contains("-")) {
            String[] parts = cleaned.split("-");
            try {
                double low = Double.parseDouble(parts[0].trim());
                double high = Double.parseDouble(parts[1].trim());
                return (low + high) / 2.0;
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String nullToEmpty(String s) {
        return s == null || s.trim().isEmpty() ? "未知" : s.trim();
    }

    /**
     * 按 value 降序排列，收集到 LinkedHashMap。
     */
    private static Map<String, Long> sortByValueDesc(Map<String, Long> map) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    /**
     * 将计数 Map 转为占比百分比 Map（保留两位小数），降序排列。
     */
    private static Map<String, Double> toProportionMap(Map<String, Long> countMap, long total) {
        return countMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> Math.round(e.getValue() * 10000.0 / total) / 100.0,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    private static void printMapLong(Map<String, Long> map) {
        for (Map.Entry<String, Long> entry : map.entrySet()) {
            log.info("{} -> {}", entry.getKey(), entry.getValue());
        }
    }

    private static void printMapDouble(Map<String, Double> map) {
        for (Map.Entry<String, Double> entry : map.entrySet()) {
            log.info("{} -> {}%", entry.getKey(), entry.getValue());
        }
    }
}
