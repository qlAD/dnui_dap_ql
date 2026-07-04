package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;
import cn.edu.neusoft.cs.dap.storage.haodf.HaodfExcelDiseaseWriter;

import java.util.HashMap;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 疾病数据清洗转换器：去除 HTML 标签、填充缺失值、推断标志位。
 */
public class HaodfDiseaseTransformer {

    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    /**
     * 数据预处理：清洗 HTML 标签，填充缺失值，推断吸烟/饮酒/运动/死亡风险标志位。
     */
    public void transform() {
        HaodfDiseaseReader reader = new HaodfExcelDiseaseReader();
        // TODO 这里继续实现使用配置文件的方式获取 Reader 的实现

        List<HaodfDisease> list = reader.read(new HashMap<>());
        list.forEach(disease -> {
            disease.setIntroduction(filterHtmlTags(disease.getIntroduction()));
            disease.setEtiology(filterHtmlTags(disease.getEtiology()));
            disease.setSymptoms(filterHtmlTags(disease.getSymptoms()));
            disease.setPreventiveMeasures(filterHtmlTags(disease.getPreventiveMeasures()));
            disease.setDiagnosticTests(filterHtmlTags(disease.getDiagnosticTests()));
            disease.setTreatmentMethods(filterHtmlTags(disease.getTreatmentMethods()));
            disease.setNutritionAndDiet(filterHtmlTags(disease.getNutritionAndDiet()));
            disease.setPrecautions(filterHtmlTags(disease.getPrecautions()));
            disease.setRehabilitationExercises(filterHtmlTags(disease.getRehabilitationExercises()));
            disease.setPrognosis(filterHtmlTags(disease.getPrognosis()));
            disease.setResearchAndAdvancements(filterHtmlTags(disease.getResearchAndAdvancements()));

            // 增加是否导致死亡的列
            disease.setPossibleDeath(possibleDeath(disease.getPrognosis()));
            // 增加是否与吸烟相关的列
            disease.setRelatedToSmoking(relatedToSmoking(disease.getEtiology()));
            // 增加是否与饮酒相关的列
            disease.setRelatedToDrinking(relatedToDrinking(disease.getEtiology()));
            // 增加是否需要运动的列
            disease.setNeedExercise(needExercise(disease.getPreventiveMeasures()));
        });

        HaodfExcelDiseaseWriter writer = new HaodfExcelDiseaseWriter();
        writer.update(list, new HashMap<>());
    }

    private static String filterHtmlTags(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return HTML_TAG_PATTERN.matcher(input).replaceAll("");
        }
        return "无";
    }

    private static int possibleDeath(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return (input.contains("死亡") || input.contains("危及生命")) ? 1 : 0;
        }
        return 0;
    }

    private static int relatedToSmoking(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return input.contains("吸烟") ? 1 : 0;
        }
        return 0;
    }

    private static int relatedToDrinking(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return input.contains("饮酒") ? 1 : 0;
        }
        return 0;
    }

    private static int needExercise(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return input.contains("运动") ? 1 : 0;
        }
        return 0;
    }

    public static void main(String[] args) {
        HaodfDiseaseTransformer transformer = new HaodfDiseaseTransformer();
        transformer.transform();
        System.out.println("数据清洗转换完成！");
    }
}
