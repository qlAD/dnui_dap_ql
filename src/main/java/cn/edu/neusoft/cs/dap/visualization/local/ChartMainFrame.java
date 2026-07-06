package cn.edu.neusoft.cs.dap.visualization.local;

import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import cn.edu.neusoft.cs.dap.visualization.common.BaseChartFrame;
import cn.edu.neusoft.cs.dap.visualization.common.ChartBuilder;
import org.jfree.chart.JFreeChart;

/**
 * 本地疾病数据分析仪表盘。
 */
public class ChartMainFrame extends BaseChartFrame {

    public static void main(String[] args) {
        new ChartMainFrame().launch();
    }

    @Override
    protected String getWindowTitle() {
        return "本地疾病数据分析";
    }

    @Override
    protected boolean[] getLegendConfig() {
        return new boolean[]{true, false, true, false, false, true};
    }

    @Override
    protected JFreeChart[] createCharts() {
        // 共享同一个 Calculator 实例。
        LocalDiseaseCalculator calc = new LocalDiseaseCalculator();
        return new JFreeChart[]{
                ChartBuilder.createBarChart("按科室统计疾病数量", "科室", "数量", calc.countByDepartment()),
                ChartBuilder.createRingChart("按子科室统计疾病数量占比", calc.countBySubDepartmentProportion()),
                ChartBuilder.createBarChart("症状关键词出现频次 Top30", "症状关键词", "频次", calc.countBySymptomKeyword()),
                ChartBuilder.createPieChart("按治疗方式统计疾病数量占比", calc.countByCureWayProportion()),
                ChartBuilder.createPieChart("按医保状态统计疾病数量占比", calc.countByYibaoStatusProportion()),
                ChartBuilder.createLineChart("治愈概率区间疾病数量分布", "治愈概率区间", "数量", calc.countByCuredProbRange()),
        };
    }
}
