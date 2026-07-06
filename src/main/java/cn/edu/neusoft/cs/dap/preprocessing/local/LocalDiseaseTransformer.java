package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.dap.storage.local.LocalCSVDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.local.LocalExcelDiseaseWriter;
import cn.edu.neusoft.cs.dap.storage.local.LocalSqliteDiseaseWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 本地疾病数据清洗转换器：去除 HTML 标签、填充缺失值、推断标志位。
 *
 * <p>至少包含以下 6 个推断：
 * <ol>
 *   <li>是否可能导致死亡 — 基于治愈概率、症状中的关键词</li>
 *   <li>是否与吸烟有关 — 基于病因中是否提及"吸烟"</li>
 *   <li>是否与饮酒有关 — 基于病因中是否提及"饮酒"</li>
 *   <li>是否需要锻炼 — 基于预防措施中是否提及"运动"或"锻炼"</li>
 *   <li>是否具有传染性 — 基于传播方式是否非空且非"无"</li>
 *   <li>是否为慢性病 — 基于治疗周期中是否提及长期/终身/慢性等关键词</li>
 * </ol>
 */
public class LocalDiseaseTransformer {

    private static final Logger log = LoggerFactory.getLogger(LocalDiseaseTransformer.class);
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    /**
     * 数据预处理：清洗 HTML 标签，填充缺失值，推断所有标志位。
     */
    public void transform() {
        LocalDiseaseReader reader = new LocalExcelDiseaseReader();

        List<LocalDisease> list = reader.read(new HashMap<>());
        list.forEach(disease -> {
            // 清洗 HTML 标签
            disease.setDesc(filterHtmlTags(disease.getDesc()));
            disease.setCause(filterHtmlTags(disease.getCause()));
            disease.setPrevent(filterHtmlTags(disease.getPrevent()));
            disease.setSymptom(filterHtmlTags(disease.getSymptom()));
            disease.setCureDepartment(filterHtmlTags(disease.getCureDepartment()));
            disease.setCureWay(filterHtmlTags(disease.getCureWay()));
            disease.setCureLasttime(filterHtmlTags(disease.getCureLasttime()));
            disease.setCuredProb(filterHtmlTags(disease.getCuredProb()));
            disease.setCostMoney(filterHtmlTags(disease.getCostMoney()));
            disease.setCheck(filterHtmlTags(disease.getCheck()));
            disease.setRecommandDrug(filterHtmlTags(disease.getRecommandDrug()));
            disease.setAcompany(filterHtmlTags(disease.getAcompany()));
            disease.setYibaoStatus(filterHtmlTags(disease.getYibaoStatus()));
            disease.setGetProb(filterHtmlTags(disease.getGetProb()));
            disease.setGetWay(filterHtmlTags(disease.getGetWay()));

            // —— 推断字段 ——

            // 1. 是否可能导致死亡（基于治愈概率 + 症状）
            disease.setPossibleDeath(possibleDeath(disease.getCuredProb(), disease.getSymptom()));

            // 2. 是否与吸烟有关（基于病因）
            disease.setRelatedToSmoking(relatedToSmoking(disease.getCause()));

            // 3. 是否与饮酒有关（基于病因）
            disease.setRelatedToDrinking(relatedToDrinking(disease.getCause()));

            // 4. 是否需要锻炼（基于预防）
            disease.setNeedExercise(needExercise(disease.getPrevent()));

            // 5. 是否具有传染性（基于传播方式）
            disease.setIsInfectious(isInfectious(disease.getGetWay()));

            // 6. 是否为慢性病（基于治疗周期）
            disease.setIsChronic(isChronic(disease.getCureLasttime()));
        });

        LocalExcelDiseaseWriter excelWriter = new LocalExcelDiseaseWriter();
        excelWriter.write(list);

        LocalCSVDiseaseWriter csvWriter = new LocalCSVDiseaseWriter("local_disease.csv");
        csvWriter.write(list);

        LocalSqliteDiseaseWriter sqliteWriter = new LocalSqliteDiseaseWriter();
        sqliteWriter.write(list);

        log.info("本地疾病数据清洗转换完成！共处理 {} 条记录。", list.size());
    }

    private static String filterHtmlTags(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return HTML_TAG_PATTERN.matcher(input).replaceAll("");
        }
        return "无";
    }

    /**
     * 推断是否可能导致死亡。
     * 依据：治愈概率或症状中包含死亡、致命、危及生命、无法治愈等关键词。
     */
    private static int possibleDeath(String curedProb, String symptom) {
        String combined = (curedProb != null ? curedProb : "")
                + (symptom != null ? symptom : "");
        if (!combined.trim().isEmpty()) {
            if (combined.contains("死亡") || combined.contains("致命")
                    || combined.contains("危及生命") || combined.contains("无法治愈")
                    || combined.contains("致死") || combined.contains("低治愈率")) {
                return 1;
            }
        }
        return 0;
    }

    /**
     * 推断是否与吸烟有关。
     * 依据：病因中包含"吸烟"关键词。
     */
    private static int relatedToSmoking(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return input.contains("吸烟") ? 1 : 0;
        }
        return 0;
    }

    /**
     * 推断是否与饮酒有关。
     * 依据：病因中包含"饮酒"关键词。
     */
    private static int relatedToDrinking(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return input.contains("饮酒") ? 1 : 0;
        }
        return 0;
    }

    /**
     * 推断是否需要锻炼。
     * 依据：预防措施中包含"运动"或"锻炼"关键词。
     */
    private static int needExercise(String input) {
        if (input != null && !input.trim().isEmpty()) {
            return (input.contains("运动") || input.contains("锻炼")) ? 1 : 0;
        }
        return 0;
    }

    /**
     * 推断是否具有传染性。
     * 依据：传播方式非空且不是"无"时，认为具有传染性。
     */
    private static int isInfectious(String input) {
        if (input != null && !input.trim().isEmpty()) {
            String trimmed = input.trim();
            return (!trimmed.equals("无") && !trimmed.equals("无传染性")) ? 1 : 0;
        }
        return 0;
    }

    /**
     * 推断是否为慢性病。
     * 依据：治疗周期中包含长期、终身、慢性、迁延等关键词。
     */
    private static int isChronic(String input) {
        if (input != null && !input.trim().isEmpty()) {
            if (input.contains("长期") || input.contains("终身")
                    || input.contains("慢性") || input.contains("数年")
                    || input.contains("迁延") || input.contains("持续性")) {
                return 1;
            }
        }
        return 0;
    }

    public static void main(String[] args) {
        LocalDiseaseTransformer transformer = new LocalDiseaseTransformer();
        transformer.transform();
    }
}
