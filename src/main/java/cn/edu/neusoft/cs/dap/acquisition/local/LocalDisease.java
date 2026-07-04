package cn.edu.neusoft.cs.dap.acquisition.local;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

/**
 * 本地疾病网站实体。
 */
@Data
public class LocalDisease {

    @Excel(name = "序号")
    private String id;

    @Excel(name = "一级目录")
    private String categoryLevel1Name;

    @Excel(name = "二级目录")
    private String categoryLevel2Name;

    @Excel(name = "疾病名称")
    private String diseaseName;

    @Excel(name = "疾病标识")
    private String diseaseSlug;

    @Excel(name = "疾病简介")
    private String desc;

    @Excel(name = "病因")
    private String cause;

    @Excel(name = "预防")
    private String prevent;

    @Excel(name = "症状")
    private String symptom;

    @Excel(name = "就诊科室")
    private String cureDepartment;

    @Excel(name = "治疗方式")
    private String cureWay;

    @Excel(name = "治疗周期")
    private String cureLasttime;

    @Excel(name = "治愈概率")
    private String curedProb;

    @Excel(name = "治疗费用")
    private String costMoney;

    @Excel(name = "检查项目")
    private String check;

    @Excel(name = "推荐药品")
    private String recommandDrug;

    @Excel(name = "并发症")
    private String acompany;

    @Excel(name = "医保状态")
    private String yibaoStatus;

    @Excel(name = "发病率")
    private String getProb;

    @Excel(name = "传播方式")
    private String getWay;

    // 推断字段由 LocalDiseaseTransformer 填充

    @Excel(name = "是否可能导致死亡")
    private int possibleDeath;

    @Excel(name = "是否与吸烟有关")
    private int relatedToSmoking;

    @Excel(name = "是否与饮酒有关")
    private int relatedToDrinking;

    @Excel(name = "是否需要锻炼")
    private int needExercise;

    @Excel(name = "是否具有传染性")
    private int isInfectious;

    @Excel(name = "是否为慢性病")
    private int isChronic;
}
