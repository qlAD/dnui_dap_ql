package cn.edu.neusoft.cs.dap.visualization.haodf;

import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import cn.edu.neusoft.cs.dap.visualization.common.BaseChartFrame;
import cn.edu.neusoft.cs.dap.visualization.common.ChartBuilder;
import org.jfree.chart.JFreeChart;

/**
 * 好大夫疾病数据分析仪表盘。
 */
public class ChartMainFrame extends BaseChartFrame {

    public static void main(String[] args) {
        new ChartMainFrame().launch();
    }

    @Override
    protected String getWindowTitle() {
        return "疾病数据分析";
    }

    @Override
    protected boolean[] getLegendConfig() {
        // 柱状图隐藏图例，饼图 / 环形图显示图例
        return new boolean[]{true, true, false, false, false, false};
    }

    @Override
    protected JFreeChart[] createCharts() {
        // 共享同一个 Calculator 实例
        HaodfDiseaseCalculator calc = new HaodfDiseaseCalculator();
        return new JFreeChart[]{
                ChartBuilder.createBarChart("疾病大类-疾病数量分析 top5", "疾病大类", "数量", calc.countDiseaseByLevel1()),
                ChartBuilder.createBarChart("疾病中类-疾病数量分析 top5", "疾病中类", "数量", calc.countDiseaseByLevel2()),
                ChartBuilder.createRingChart("可能导致死亡的疾病统计", calc.countPossibleDeath()),
                ChartBuilder.createPieChart("饮酒与疾病的关系", calc.countDiseaseByDrinking()),
                ChartBuilder.createPieChart("吸烟与疾病的关系", calc.countDiseaseBySmoking()),
                ChartBuilder.createRingChart("运动可预防的疾病数量分析", calc.countDiseaseByExercise()),
        };
    }
}