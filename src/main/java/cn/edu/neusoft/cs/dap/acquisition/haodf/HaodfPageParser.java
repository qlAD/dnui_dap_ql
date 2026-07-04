package cn.edu.neusoft.cs.dap.acquisition.haodf;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/**
 * 好大夫页面解析工具。
 */
public final class HaodfPageParser {

    private HaodfPageParser() {
    }

    /**
     * 检测响应体是否触发了反爬拦截。
     */
    public static boolean isAntiCrawlerBlock(String body) {
        return body.contains("captcha") || body.contains("antwaf") || body.contains("disposeAction");
    }

    /**
     * 补全相对 URL 为绝对 URL。
     */
    public static String resolveUrl(String url) {
        if (!url.startsWith("https")) {
            return "https://www.haodf.com" + url;
        }
        return url;
    }

    /**
     * 从疾病列表页 URL 推导出介绍页 URL。
     */
    public static String toJieshaoUrl(String listUrl) {
        String u = listUrl.split("\\?")[0];
        if (u.endsWith("/jieshao.html")) {
            return u;
        }
        if (u.endsWith("/tuijian-doctor.html")) {
            return u.substring(0, u.length() - "/tuijian-doctor.html".length()) + "/jieshao.html";
        }
        if (u.endsWith(".html")) {
            return u.substring(0, u.length() - ".html".length()) + "/jieshao.html";
        }
        return u + "/jieshao.html";
    }

    /**
     * 将 HTML 元素中的格式化文本提取为纯文本，保留段落换行。
     */
    public static String extractText(Element el) {
        Element clone = el.clone();
        clone.select("p, li, h1, h2, h3, h4, h5, h6, br").after("");
        String text = clone.text();
        return text.replace("", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }

    /**
     * 从疾病介绍页 HTML 中解析详情字段并回填到实体。
     */
    public static void populateDiseaseDetail(Document document, HaodfDisease disease) {
        // 介绍页标题作为疾病名称
        Element titleEl = document.selectFirst("h1.i-t-title");
        if (titleEl != null && !titleEl.text().trim().isEmpty()) {
            disease.setDiseaseName(titleEl.text().trim());
        }

        // 按 data-key 映射到实体字段
        for (Element contentEl : document.select("div.l-content")) {
            String key = contentEl.attr("data-key");
            Element textEl = contentEl.selectFirst("div.l-c-text");
            if (textEl == null) {
                continue;
            }
            String text = extractText(textEl);
            switch (key) {
                case "介绍":
                    disease.setIntroduction(text);
                    break;
                case "发病原因":
                    disease.setEtiology(text);
                    break;
                case "症状表现":
                    disease.setSymptoms(text);
                    break;
                case "如何预防":
                    disease.setPreventiveMeasures(text);
                    break;
                case "检查":
                    disease.setDiagnosticTests(text);
                    break;
                case "治疗方式":
                    disease.setTreatmentMethods(text);
                    break;
                case "营养与饮食":
                    disease.setNutritionAndDiet(text);
                    break;
                case "注意事项":
                    disease.setPrecautions(text);
                    break;
                case "康复锻炼":
                    disease.setRehabilitationExercises(text);
                    break;
                case "预后":
                    disease.setPrognosis(text);
                    break;
                case "学术/新进展":
                    disease.setResearchAndAdvancements(text);
                    break;
                default:
                    break;
            }
        }
    }
}
