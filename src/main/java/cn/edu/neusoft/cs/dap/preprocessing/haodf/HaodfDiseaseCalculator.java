package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;
import cn.edu.neusoft.cs.common.ExcelReader;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 使用 java 的 Stream 处理 excel 文件的数据
 **/
public class HaodfDiseaseCalculator {
    private static List<HaodfDisease> diseaseList = null;

    public static void main(String[] args) {
        HaodfDiseaseCalculator calculator = new HaodfDiseaseCalculator();

        // 1. 一级分类 Top5
        System.out.println("========== 一级分类统计（Top 5）==========");
        Map<String, Long> level1 = calculator.countDiseaseByLevel1();
        printMap(level1);

        // 2. 二级分类 Top5
        System.out.println("\n========== 二级分类统计（Top 5）==========");
        Map<String, Long> level2 = calculator.countDiseaseByLevel2();
        printMap(level2);

        // 3. 吸烟相关
        System.out.println("\n========== 吸烟关系统计 ==========");
        Map<String, Long> smoking = calculator.countDiseaseBySmoking();
        printMap(smoking);

        // 4. 饮酒相关
        System.out.println("\n========== 饮酒关系统计 ==========");
        Map<String, Long> drinking = calculator.countDiseaseByDrinking();
        printMap(drinking);

        // 5. 运动相关
        System.out.println("\n========== 运动关系统计 ==========");
        Map<String, Long> exercise = calculator.countDiseaseByExercise();
        printMap(exercise);

        // 6. 死亡风险
        System.out.println("\n========== 死亡风险统计 ==========");
        Map<String, Long> death = calculator.countPossibleDeath();
        printMap(death);
    }

    private static void printMap(Map<String, Long> map) {
        for (Map.Entry<String, Long> entry : map.entrySet()) {
            System.out.println(entry.getKey() + " -> " + entry.getValue() + " 种疾病");
        }
    }

    public HaodfDiseaseCalculator() {
        this.initData();
    }

    private void initData() {
        if (diseaseList == null) {
            ExcelReader reader = new ExcelReader();
            HashMap<String, Object> map = new HashMap<>();
            map.put("POJO_CLASS", HaodfDisease.class);
            String filePath = GlobalParameters.getOutputDir() + "/haodf_disease.xlsx";
            diseaseList = reader.read(filePath, map);
        }
    }

    public Map<String, Long> countDiseaseByLevel1() {
        System.out.println("原始分类数量: " +
                diseaseList.stream().map(HaodfDisease::getCategoryLevel1Name).distinct().count());

        Map<String, Long> intermediate = diseaseList.stream()
                .collect(Collectors.groupingBy(
                        HaodfDisease::getCategoryLevel1Name,
                        Collectors.counting()
                ));

        System.out.println("分组后结果: " + intermediate);

        return intermediate.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    public Map<String, Long> countDiseaseByLevel2() {
        System.out.println("原始分类数量: " +
                diseaseList.stream().map(HaodfDisease::getCategoryLevel2Name).distinct().count());

        Map<String, Long> intermediate = diseaseList.stream()
                .collect(Collectors.groupingBy(
                        HaodfDisease::getCategoryLevel2Name,
                        Collectors.counting()
                ));

        System.out.println("分组后结果: " + intermediate);

        return intermediate.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    public Map<String, Long> countDiseaseBySmoking() {
        // 1. 分组统计
        Map<String, Long> grouped = new HashMap<>();
        for (HaodfDisease d : diseaseList) {
            String key;
            int val = d.getRelatedToSmoking();
            if (val == 1) {
                key = "吸烟";
            } else if (val == 0) {
                key = "无";
            } else {
                key = "其他";
            }
            grouped.put(key, grouped.getOrDefault(key, 0L) + 1);
        }
        // 2. 转换为疾病列表并排序
        List<Map.Entry<String, Long>> entries = new ArrayList<>(grouped.entrySet());
        entries.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue())); // 降序排序

        // 3. 收集回 LinkedHashMap 保持顺序
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : entries) {
            result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    public Map<String, Long> countDiseaseByDrinking() {
        // 1. 分组统计
        Map<String, Long> countMap = new HashMap<>();
        for (HaodfDisease disease : diseaseList) {
            String key;
            int val = disease.getRelatedToDrinking();
            if (val == 1) {
                key = "饮酒";
            } else if (val == 0) {
                key = "无";
            } else {
                key = "其他";
            }
            countMap.put(key, countMap.getOrDefault(key, 0L) + 1);
        }

        // 2. 转换为列表并排序
        List<Map.Entry<String, Long>> entries = new ArrayList<>(countMap.entrySet());
        entries.sort((e1, e2) -> Long.compare(e2.getValue(), e1.getValue()));

        // 3. 按排序结果创建新Map
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : entries) {
            result.put(entry.getKey(), entry.getValue());
        }

        return result;
    }

    public Map<String, Long> countDiseaseByExercise() {
        // 1. 分组统计
        Map<String, Long> countMap = new HashMap<>();
        for (HaodfDisease disease : diseaseList) {
            String category;
            int exerciseValue = disease.getNeedExercise();

            if (exerciseValue == 1) {
                category = "运动可预防";
            } else if (exerciseValue == 0) {
                category = "无";
            } else {
                category = "其他";
            }

            countMap.put(category, countMap.getOrDefault(category, 0L) + 1);
        }

        // 2. 转换为列表并排序
        List<Map.Entry<String, Long>> sortedEntries = new ArrayList<>(countMap.entrySet());
        sortedEntries.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        // 3. 创建有序结果 Map
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : sortedEntries) {
            result.put(entry.getKey(), entry.getValue());
        }

        return result;
    }

    public Map<String, Long> countPossibleDeath() {
        // 1. 创建统计 Map
        Map<String, Long> resultMap = new HashMap<>();

        // 2. 遍历并分类统计
        for (HaodfDisease disease : diseaseList) {
            String key;
            int deathRisk = disease.getPossibleDeath();

            if (deathRisk == 1) {
                key = "有死亡风险";
            } else if (deathRisk == 0) {
                key = "无";
            } else {
                key = "其他";
            }

            resultMap.put(key, resultMap.getOrDefault(key, 0L) + 1);
        }

        // 3. 转换为 List 并排序
        List<Map.Entry<String, Long>> entryList = new ArrayList<>(resultMap.entrySet());
        entryList.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        // 4. 重新放入 LinkedHashMap 保持顺序
        Map<String, Long> finalResult = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : entryList) {
            finalResult.put(entry.getKey(), entry.getValue());
        }

        return finalResult;
    }
}
