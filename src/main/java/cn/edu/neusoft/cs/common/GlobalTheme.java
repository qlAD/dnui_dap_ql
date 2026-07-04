package cn.edu.neusoft.cs.common;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.*;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.xy.XYBubbleRenderer;
import org.jfree.chart.renderer.xy.XYItemRenderer;

import java.awt.*;
import java.text.DecimalFormat;
import java.util.Random;

public class GlobalTheme {
    private static GlobalTheme gt = null;
    private static StandardChartTheme theme = theme = null;

    private static Paint[] predefinedColors = new Paint[]{
            //色彩风格1
            //new Color(0x4ea397), new Color(0x22c3aa), new Color(0x7bd9a5), new Color(0xd0648a), new Color(0xf58db2),new Color(0xf2b3c9)
            //色彩风格2
            new Color(253, 105, 65), new Color(150, 206, 82), new Color(255, 217, 102), new Color(66, 188, 225), new Color(0, 132, 198), new Color(219, 47, 40)
            //色彩风格3
            //new Color(23, 118, 182), new Color(215, 36, 31), new Color(255, 127, 0), new Color(36, 163, 34), new Color(149, 100, 191),new Color(139, 54, 96)
            // 色彩风格4
            //new Color(0x6A1B9A), new Color(0xAB47BC), new Color(0x7E57C2), new Color(0x5C6BC0), new Color(0x42A5F5), new Color(0x26C6DA)
    };

    private GlobalTheme() {
    }

    private void init() {
        theme = new StandardChartTheme("CustomTheme");
        theme.setPlotBackgroundPaint(Color.WHITE); // 设置图表背景色
        theme.setExtraLargeFont(new Font("微软雅黑", Font.BOLD, 30)); // 设置标题字体
        theme.setLargeFont(new Font("微软雅黑", Font.BOLD, 15)); // 设置图例字体
        theme.setRegularFont(new Font("微软雅黑", Font.PLAIN, 12)); // 设置轴向标签字体
        theme.setRangeGridlinePaint(Color.BLACK); // 设置网格线颜色
        theme.setBaselinePaint(Color.BLACK); // 设置基准线颜色
        theme.setItemLabelPaint(Color.BLACK); // 设置数据标签颜色
//        theme.setSeriesPaint(0, Color.BLUE);
    }

    private Paint[] getThemeColors() {
        Paint[] c = predefinedColors.clone();
        shuffleArray(c);
        return c;
    }

    // Function to shuffle the array using Fisher-Yates shuffle algorithm
    public static void shuffleArray(Paint[] array) {
        int n = array.length;
        Random rand = new Random();

        for (int i = n - 1; i > 0; i--) {
            // Generate a random index j such that 0 <= j <= i
            int j = rand.nextInt(i + 1);

            // Swap array[i] with the element at random index j
            Paint temp = array[i];
            array[i] = array[j];
            array[j] = temp;
        }
    }

    public static GlobalTheme getInstance() {
        if (gt == null) {
            gt = new GlobalTheme();
            gt.init();
        }
        return gt;
    }

    public void apply(JFreeChart chart) {
        //JFreeChart原生主题测试
//        ChartTheme theme1 = StandardChartTheme.createDarknessTheme();
//        ChartTheme theme1 = StandardChartTheme.createJFreeTheme();
//        ChartTheme theme1 = StandardChartTheme.createLegacyTheme();
//        theme1.apply(chart);

        theme.apply(chart);
        Plot plot = chart.getPlot();
        if (plot instanceof CategoryPlot) {
            gt.applyCategoryColors(chart.getCategoryPlot());
        } else if (plot instanceof PiePlot) {
            gt.applyPieSectionColors(chart);
        }
        if (isBarChart(chart)) {
            gt.applySeriesColors(chart);
        } else if (isBubbleChart(chart)) {
            applyBubbleColors(chart);
        }
    }

    private void applyBubbleColors(JFreeChart chart) {
        // 获取图表的 XYPlot（XY 坐标系）
        XYPlot plot = (XYPlot) chart.getPlot();
        plot.getRenderer();
        XYBubbleRenderer renderer = (XYBubbleRenderer) plot.getRenderer();
        Paint[] colors = getThemeColors();
        int size = plot.getDataset().getSeriesCount();
        for (int i = 0; i < size; i++) {
            int index = colors.length > i ? i : i % colors.length;
            renderer.setSeriesPaint(i, colors[index]);
        }
    }

    private void applyPieSectionColors(JFreeChart chart) {
        PiePlot plot = (PiePlot) chart.getPlot();
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator(
                "{0}: {1} ({2})",
                new DecimalFormat("0"),
                new DecimalFormat("0%")
        ));

        int count = plot.getDataset().getItemCount();
        Paint[] colors = predefinedColors;//getThemeColors();
        for (int i = 0; i < count; i++) {
            int index = colors.length > i ? i : i % colors.length;
            plot.setSectionPaint(plot.getDataset().getKey(i), colors[index]);
        }

    }

    private void applySeriesColors(JFreeChart chart) {
        CategoryPlot plot = (CategoryPlot) chart.getPlot();

        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        Paint[] colors = getThemeColors();
        int size = plot.getDataset().getColumnCount();
        for (int i = 0; i < size; i++) {
            int index = colors.length > i ? i : i % colors.length;
            renderer.setSeriesPaint(i, colors[index]);
        }
        renderer.setShadowVisible(false);
        renderer.setDrawBarOutline(false);
        renderer.setGradientPaintTransformer(null);
        renderer.setBarPainter(new org.jfree.chart.renderer.category.StandardBarPainter()); // Use flat bar painter
    }

    private void applyCategoryColors(CategoryPlot plot) {
        DefaultDrawingSupplier drawingSupplier = new DefaultDrawingSupplier(
                predefinedColors,
                DefaultDrawingSupplier.DEFAULT_OUTLINE_PAINT_SEQUENCE,
                DefaultDrawingSupplier.DEFAULT_STROKE_SEQUENCE,
                DefaultDrawingSupplier.DEFAULT_OUTLINE_STROKE_SEQUENCE,
                DefaultDrawingSupplier.DEFAULT_SHAPE_SEQUENCE
        );

        plot.setDrawingSupplier(drawingSupplier);
    }

    private boolean isBarChart(JFreeChart chart) {
        Plot plot = chart.getPlot();
        if (plot instanceof CategoryPlot) {
            // 这里假设我们只对基于 CategoryPlot 的 BarChart 感兴趣
            if (((CategoryPlot) plot).getRenderer() instanceof BarRenderer) {
                return true;
            }
        }
        return false;
    }

    private boolean isBubbleChart(JFreeChart chart) {
        Plot plot = chart.getPlot();
        if (plot instanceof XYPlot) {
            XYItemRenderer renderer = ((XYPlot) plot).getRenderer();
            if (renderer instanceof XYBubbleRenderer) {
                return true;
            }
        }
        return false;
    }

}