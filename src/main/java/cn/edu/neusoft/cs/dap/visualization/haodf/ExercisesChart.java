package cn.edu.neusoft.cs.dap.visualization.haodf;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import java.util.Map;

/**
 * 运动可预防疾病数量分析环形图
 */
public class ExercisesChart {

    public JFreeChart createChart() {
        DefaultPieDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createRingChart(
                "运动可预防的疾病数量分析",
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
        Map<String, Long> map = calculator.countDiseaseByExercise();
        map.forEach(dataset::setValue);
        return dataset;
    }
}