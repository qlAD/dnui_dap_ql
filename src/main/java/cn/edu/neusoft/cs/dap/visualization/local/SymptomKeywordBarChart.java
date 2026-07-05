package cn.edu.neusoft.cs.dap.visualization.local;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

import java.util.Map;

/**
 * 按症状关键词统计出现频次 Top30 - 柱状图
 */
public class SymptomKeywordBarChart {

    public JFreeChart createChart() {
        DefaultCategoryDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createBarChart(
                "症状关键词出现频次 Top30",
                "症状关键词",
                "频次",
                dataset
        );

        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultCategoryDataset createDataset() {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        LocalDiseaseCalculator calculator = new LocalDiseaseCalculator();
        Map<String, Long> map = calculator.countBySymptomKeyword();
        map.forEach((key, value) -> dataset.setValue(value, "", key));
        return dataset;
    }
}
