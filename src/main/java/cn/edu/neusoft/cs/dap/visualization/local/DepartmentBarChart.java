package cn.edu.neusoft.cs.dap.visualization.local;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

import java.util.Map;

/**
 * 按科室统计疾病数量 - 柱状图
 */
public class DepartmentBarChart {

    public JFreeChart createChart() {
        DefaultCategoryDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createBarChart(
                "按科室统计疾病数量",
                "科室",
                "数量",
                dataset
        );

        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultCategoryDataset createDataset() {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        LocalDiseaseCalculator calculator = new LocalDiseaseCalculator();
        Map<String, Long> map = calculator.countByDepartment();
        map.forEach((key, value) -> dataset.setValue(value, "", key));
        return dataset;
    }
}
