package cn.edu.neusoft.cs.qiaolin01;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 疾病信息存储测试类
 * 实现疾病信息参数校验、异常捕获重抛、SLF4J 日志打印功能
 */
public class DiseaseTest {
    private static final Integer MAX_PATIENT_NUM = 10000;
    private static final Logger SYSTEM_LOG = LoggerFactory.getLogger(DiseaseTest.class);

    /**
     * 疾病信息存储业务方法
     *
     * @param diseaseName  疾病名称
     * @param patientCount 患病人数
     * @throws IllegalArgumentException 不满足校验规则时抛出
     */
    public void storeDisease(String diseaseName, Integer patientCount) {
        try {
            SYSTEM_LOG.info("待保存疾病名称：{}，患病人数：{}", diseaseName, patientCount);

            if (diseaseName == null || diseaseName.trim().isEmpty()) {
                throw new IllegalArgumentException("名称非法");
            }

            if (patientCount == null || patientCount <= 0 || patientCount > MAX_PATIENT_NUM) {
                throw new IllegalArgumentException("人数非法");
            }

            System.out.println("疾病信息保存成功");

        } catch (IllegalArgumentException e) {
            SYSTEM_LOG.error("参数校验失败，疾病名称：{}，患病人数：{}，异常原因：{}",
                    diseaseName, patientCount, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 程序入口主方法
     * 执行逻辑：实例化当前类对象，分两次调用 storeDisease
     * 1. 传入合法参数("流感", 100)
     * 2. 传入非法参数(null, 300)，触发参数异常
     *
     * @param args 命令行启动参数数组
     */
    public static void main(String[] args) {
        DiseaseTest diseaseTest = new DiseaseTest();
        diseaseTest.storeDisease("流感", 100);
        try {
            diseaseTest.storeDisease(null, 300);
        } catch (IllegalArgumentException e) {
            SYSTEM_LOG.error("主方法捕获异常", e);
        }
    }
}