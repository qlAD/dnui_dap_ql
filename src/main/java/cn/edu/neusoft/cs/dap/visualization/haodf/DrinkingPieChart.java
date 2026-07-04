package cn.edu.neusoft.cs.dap.visualization.haodf;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import java.util.Map;

/**
 * 饮酒与疾病关系饼图
 */
public class DrinkingPieChart {

    public JFreeChart createChart() {
        DefaultPieDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createPieChart(
                "饮酒与疾病的关系",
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
        HaodfDiseaseCalculator calculator = new HaodfDiseaseCalculator();
        Map<String, Long> map = calculator.countDiseaseByDrinking();
        map.forEach(dataset::setValue);
        return dataset;
    }
}