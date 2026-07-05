package cn.edu.neusoft.cs.dap.visualization.local;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

import java.util.Map;

/**
 * 按治愈概率区间统计疾病数量分布 - 柱状图
 */
public class CuredProbBarChart {

    public JFreeChart createChart() {
        DefaultCategoryDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createBarChart(
                "治愈概率区间疾病数量分布",
                "治愈概率区间",
                "数量",
                dataset
        );

        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultCategoryDataset createDataset() {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        LocalDiseaseCalculator calculator = new LocalDiseaseCalculator();
        Map<String, Long> map = calculator.countByCuredProbRange();
        map.forEach((key, value) -> dataset.setValue(value, "", key));
        return dataset;
    }
}
