package cn.edu.neusoft.cs.dap.visualization.haodf;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

import java.util.Map;

/**
 * 疾病大类-疾病数量 Top5 柱状图
 */
public class CategoryLevel1Chart {

    public JFreeChart createChart() {
        DefaultCategoryDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createBarChart(
                "疾病中类-疾病数量分析 top5",
                "疾病大类",
                "数量",
                dataset
        );

        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultCategoryDataset createDataset() {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        HaodfDiseaseCalculator calculator = new HaodfDiseaseCalculator();
        Map<String, Long> map = calculator.countDiseaseByLevel1();
        map.forEach((key, value) -> dataset.setValue(value, "", key));
        return dataset;
    }
}