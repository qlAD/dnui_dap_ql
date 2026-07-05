package cn.edu.neusoft.cs.dap.visualization.local;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.*;
import java.awt.*;

public class ChartMainFrame {

    public static void main(String[] args) {
        JFrame frame = new JFrame("本地疾病数据分析");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(2000, 1600);
        // 2 行 3 列网格布局
        frame.setLayout(new GridLayout(2, 3));

        // 图表 1：按科室统计疾病数量 - 柱状图
        DepartmentBarChart departmentBarChart = new DepartmentBarChart();
        JFreeChart chart1 = departmentBarChart.createChart();
        chart1.getLegend().setVisible(false);
        ChartPanel panel1 = new ChartPanel(chart1);
        panel1.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel1);

        // 图表 2：按子科室统计疾病数量占比 - 饼图
        SubDepartmentPieChart subDepartmentPieChart = new SubDepartmentPieChart();
        JFreeChart chart2 = subDepartmentPieChart.createChart();
        ChartPanel panel2 = new ChartPanel(chart2);
        panel2.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel2);

        // 图表 3：症状关键词出现频次 - 柱状图
        SymptomKeywordBarChart symptomKeywordBarChart = new SymptomKeywordBarChart();
        JFreeChart chart3 = symptomKeywordBarChart.createChart();
        chart3.getLegend().setVisible(false);
        ChartPanel panel3 = new ChartPanel(chart3);
        panel3.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel3);

        // 图表 4：按治疗方式统计疾病数量占比 - 饼图
        CureWayPieChart cureWayPieChart = new CureWayPieChart();
        JFreeChart chart4 = cureWayPieChart.createChart();
        ChartPanel panel4 = new ChartPanel(chart4);
        panel4.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel4);

        // 图表 5：按医保状态统计疾病数量占比 - 饼图
        YibaoStatusPieChart yibaoStatusPieChart = new YibaoStatusPieChart();
        JFreeChart chart5 = yibaoStatusPieChart.createChart();
        ChartPanel panel5 = new ChartPanel(chart5);
        panel5.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel5);

        // 图表 6：治愈概率区间疾病数量分布 - 柱状图
        CuredProbBarChart curedProbBarChart = new CuredProbBarChart();
        JFreeChart chart6 = curedProbBarChart.createChart();
        chart6.getLegend().setVisible(false);
        ChartPanel panel6 = new ChartPanel(chart6);
        panel6.setPreferredSize(new Dimension(1000, 800));
        frame.add(panel6);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
