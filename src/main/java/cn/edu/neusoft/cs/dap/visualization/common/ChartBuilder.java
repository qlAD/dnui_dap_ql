package cn.edu.neusoft.cs.dap.visualization.common;

import cn.edu.neusoft.cs.common.GlobalTheme;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import java.util.Map;

/**
 * 图表构建工具。
 */
public final class ChartBuilder {

    private ChartBuilder() {
    }

    /**
     * 创建柱状图。
     *
     * @param title  图表标题
     * @param xLabel X 轴标签
     * @param yLabel Y 轴标签
     * @param data   数据（key → value）
     * @return 已应用全局主题的柱状图
     */
    public static JFreeChart createBarChart(String title, String xLabel, String yLabel,
                                            Map<String, ? extends Number> data) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        data.forEach((key, value) -> dataset.setValue(value, "", key));
        JFreeChart chart = org.jfree.chart.ChartFactory.createBarChart(title, xLabel, yLabel, dataset);
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    /**
     * 创建饼图。
     *
     * @param title 图表标题
     * @param data  数据（key → value）
     * @return 已应用全局主题的饼图
     */
    public static JFreeChart createPieChart(String title, Map<String, ? extends Number> data) {
        DefaultPieDataset dataset = new DefaultPieDataset();
        data.forEach((key, value) -> dataset.setValue(key, value));
        JFreeChart chart = org.jfree.chart.ChartFactory.createPieChart(title, dataset, true, true, false);
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    /**
     * 创建环形图。
     *
     * @param title 图表标题
     * @param data  数据（key → value）
     * @return 已应用全局主题的环形图
     */
    public static JFreeChart createRingChart(String title, Map<String, ? extends Number> data) {
        DefaultPieDataset dataset = new DefaultPieDataset();
        data.forEach((key, value) -> dataset.setValue(key, value));
        JFreeChart chart = org.jfree.chart.ChartFactory.createRingChart(title, dataset, true, true, false);
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }

    /**
     * 创建折线图。
     *
     * @param title 图表标题
     * @param data  数据（key → value，key 为 X 轴分类，value 为数值）
     * @return 已应用全局主题的折线图
     */
    public static JFreeChart createLineChart(String title, String xLabel, String yLabel,
                                             Map<String, ? extends Number> data) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        data.forEach((key, value) -> dataset.setValue(value, "", key));
        JFreeChart chart = org.jfree.chart.ChartFactory.createLineChart(
                title, xLabel, yLabel, dataset, PlotOrientation.VERTICAL,
                true, true, false);
        GlobalTheme.getInstance().apply(chart);
        return chart;
    }
}
