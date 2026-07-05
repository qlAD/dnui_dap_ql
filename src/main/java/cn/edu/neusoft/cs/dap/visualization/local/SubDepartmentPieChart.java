package cn.edu.neusoft.cs.dap.visualization.local;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import java.util.Map;

/**
 * 按子科室统计疾病数量占比 - 饼图
 */
public class SubDepartmentPieChart {

    public JFreeChart createChart() {
        DefaultPieDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createPieChart(
                "按子科室统计疾病数量占比",
                dataset,
                true,
                true,
                false
        );
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultPieDataset createDataset() {
        DefaultPieDataset dataset = new DefaultPieDataset();
        LocalDiseaseCalculator calculator = new LocalDiseaseCalculator();
        Map<String, Double> map = calculator.countBySubDepartmentProportion();
        map.forEach(dataset::setValue);
        return dataset;
    }
}
