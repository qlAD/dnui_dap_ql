package cn.edu.neusoft.cs.dap.acquisition.local;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

/**
 * 本地疾病网站 HTML 解析工具。
 * 实际 HTML 结构: h2 分区标题 + dl/dt/dd meta + li 标签列表。
 */
public final class LocalPageParser {

    private LocalPageParser() {}

    /**
     * 从疾病详情页填充 LocalDisease 实体。
     */
    public static void populateDiseaseDetail(Document doc, LocalDisease entity) {
        // 疾病名称 — h1
        Element h1 = doc.selectFirst("h1");
        if (h1 != null) {
            entity.setDiseaseName(h1.text().trim());
        }

        // Meta — dl > div > dt(label) + dd(value)
        Element dl = doc.selectFirst("dl.grid");
        if (dl != null) {
            Elements divs = dl.select("div");
            for (Element div : divs) {
                Element dt = div.selectFirst("dt");
                Element dd = div.selectFirst("dd");
                if (dt == null || dd == null) continue;
                String label = dt.text().trim();
                String value = dd.text().trim();
                switch (label) {
                    case "治疗周期": entity.setCureLasttime(value); break;
                    case "治愈概率": entity.setCuredProb(value); break;
                    case "治疗费用": entity.setCostMoney(value); break;
                    case "医保状态": entity.setYibaoStatus(value); break;
                    case "发病率":   entity.setGetProb(value); break;
                    case "传播方式": entity.setGetWay(value); break;
                }
            }
        }

        // 分区 — h2.text-sm.font-semibold 标题 + 跟随内容的父元素
        Elements h2s = doc.select("h2.text-sm.font-semibold");
        for (Element h2 : h2s) {
            String title = h2.text().trim();
            Element parent = h2.parent();
            if (parent == null) continue;

            switch (title) {
                case "疾病简介":
                    setProseField(parent, entity, "desc");
                    break;
                case "典型症状":
                    entity.setSymptom(extractTagsFromParent(parent));
                    break;
                case "病因":
                    setProseField(parent, entity, "cause");
                    break;
                case "预防":
                    setProseField(parent, entity, "prevent");
                    break;
                case "治疗信息":
                    parseTreatmentSection(parent, entity);
                    break;
                case "检查项目":
                    entity.setCheck(extractTagsFromParent(parent));
                    break;
                case "并发症":
                    entity.setAcompany(extractTagsFromParent(parent));
                    break;
            }
        }
    }

    /**
     * 从元素提取 <p class="leading-relaxed"> 文本, 设置到 entity 对应字段。
     */
    private static void setProseField(Element parent, LocalDisease entity, String field) {
        Element p = parent.selectFirst("p.leading-relaxed");
        // fallback: any direct <p>
        if (p == null) p = parent.selectFirst("p");
        if (p == null) return;
        String text = p.text().trim();
        switch (field) {
            case "desc":    entity.setDesc(text); break;
            case "cause":   entity.setCause(text); break;
            case "prevent": entity.setPrevent(text); break;
        }
    }

    /**
     * 解析"治疗信息"分区: h3 子标题 + li 标签列表。
     */
    private static void parseTreatmentSection(Element parent, LocalDisease entity) {
        Elements h3s = parent.select("h3.text-xs.text-gray-400");
        for (Element h3 : h3s) {
            String subTitle = h3.text().trim();
            Element div = h3.parent(); // h3 和 ul 在同一个 div 内
            if (div == null) continue;
            String tags = extractTagsFromParent(div);
            switch (subTitle) {
                case "就诊科室": entity.setCureDepartment(tags); break;
                case "治疗方式": entity.setCureWay(tags); break;
                case "推荐药品": entity.setRecommandDrug(tags); break;
            }
        }
    }

    /**
     * 从父元素中提取所有 li.bg-gray-100 标签文本, 用中文分号拼接。
     */
    private static String extractTagsFromParent(Element parent) {
        Elements lis = parent.select("li.bg-gray-100");
        if (lis.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Element li : lis) {
            if (sb.length() > 0) sb.append("；");
            sb.append(li.text().trim());
        }
        return sb.toString();
    }
}
