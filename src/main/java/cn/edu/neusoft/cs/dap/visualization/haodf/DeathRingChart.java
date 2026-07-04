package cn.edu.neusoft.cs.dap.visualization.haodf;

import cn.edu.neusoft.cs.common.GlobalTheme;
import cn.edu.neusoft.cs.dap.preprocessing.haodf.HaodfDiseaseCalculator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import java.util.Map;

/**
 * 可能导致死亡的疾病统计-环形图
 */
public class DeathRingChart {

    public JFreeChart createChart() {
        DefaultPieDataset dataset = createDataset();
        JFreeChart chart = ChartFactory.createRingChart(
                "可能导致死亡的疾病统计",
                dataset,
                true,   // 是否显示图例
                true,   // 是否生成tooltip提示
                false   // 是否生成URL链接
        );
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    private static DefaultPieDataset createDataset() {
        DefaultPieDataset dataset = new DefaultPieDataset();
        HaodfDiseaseCalculator calculator = new HaodfDiseaseCalculator();
        Map<String, Long> map = calculator.countPossibleDeath();
        map.forEach(dataset::setValue);
        return dataset;
    }
}