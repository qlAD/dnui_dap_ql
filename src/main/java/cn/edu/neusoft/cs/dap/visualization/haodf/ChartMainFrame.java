package cn.edu.neusoft.cs.dap.visualization.haodf;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.*;
import java.awt.*;

public class ChartMainFrame {
    public static void main(String[] args) {
        JFrame frame = new JFrame("疾病数据分析");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(2000, 1600);
        // 2 行 3 列网格布局
        frame.setLayout(new GridLayout(2, 3));

        // 图表 1：一级分类柱状图
        CategoryLevel1Chart categoryLevel1Chart = new CategoryLevel1Chart();
        JFreeChart chart1 = categoryLevel1Chart.createChart();
        chart1.getLegend().setVisible(false);
        ChartPanel panel1 = new ChartPanel(chart1);
        panel1.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel1);

        // 图表 2：二级分类柱状图
        CategoryLevel2Chart categoryLevel2Chart = new CategoryLevel2Chart();
        JFreeChart chart2 = categoryLevel2Chart.createChart();
        chart2.getLegend().setVisible(false);
        ChartPanel panel2 = new ChartPanel(chart2);
        panel2.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel2);

        // 图表 3：致死疾病环形图
        DeathRingChart deathRingChart = new DeathRingChart();
        JFreeChart chart3 = deathRingChart.createChart();
        ChartPanel panel3 = new ChartPanel(chart3);
        panel3.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel3);

        // 图表 4：饮酒饼图
        DrinkingPieChart drinkingPieChart = new DrinkingPieChart();
        JFreeChart chart4 = drinkingPieChart.createChart();
        ChartPanel panel4 = new ChartPanel(chart4);
        panel4.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel4);

        // 图表 5：吸烟饼图
        SmokingPieChart smokingPieChart = new SmokingPieChart();
        JFreeChart chart5 = smokingPieChart.createChart();
        ChartPanel panel5 = new ChartPanel(chart5);
        panel5.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel5);

        // 图表 6：运动环形图
        ExercisesChart exercisesChart = new ExercisesChart();
        JFreeChart chart6 = exercisesChart.createChart();
        ChartPanel panel6 = new ChartPanel(chart6);
        panel6.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel6);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}