package cn.edu.neusoft.cs.dap.acquisition.haodf;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

/**
 * 好大夫疾病实体，对应一条四级分类的疾病数据。
 */
@Data
public class HaodfDisease {
    @Excel(name = "序号")
    private String id;
    @Excel(name = "一级目录")
    private String categoryLevel1Name;
    @Excel(name = "二级目录")
    private String categoryLevel2Name;
    @Excel(name = "三级目录")
    private String categoryLevel3Name;
    @Excel(name = "疾病名称")
    private String diseaseName;
    @Excel(name = "疾病链接")
    private String diseaseUrl;
    @Excel(name = "疾病简介")
    private String introduction;
    @Excel(name = "发病原因")
    private String etiology;
    @Excel(name = "症状表现")
    private String symptoms;
    @Excel(name = "如何预防")
    private String preventiveMeasures;
    @Excel(name = "检查")
    private String diagnosticTests;
    @Excel(name = "治疗方式")
    private String treatmentMethods;
    @Excel(name = "营养与饮食")
    private String nutritionAndDiet;
    @Excel(name = "注意事项")
    private String precautions;
    @Excel(name = "康复锻炼")
    private String rehabilitationExercises;
    @Excel(name = "预后")
    private String prognosis;
    @Excel(name = "学术/新进展")
    private String researchAndAdvancements;
    @Excel(name = "是否可能导致死亡")
    private int possibleDeath;
    @Excel(name = "是否与吸烟有关")
    private int relatedToSmoking;
    @Excel(name = "是否与饮酒有关")
    private int relatedToDrinking;
    @Excel(name = "是否需要锻炼")
    private int needExercise;
}
