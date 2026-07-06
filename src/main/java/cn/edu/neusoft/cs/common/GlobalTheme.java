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

/**
 * 全局主题配置。
 */
public class GlobalTheme {

    // ---- 静态常量必须在 INSTANCE 初始化之前定义 ----

    private static final int BASE_TITLE_SIZE = 18;
    private static final int BASE_LEGEND_SIZE = 11;
    private static final int BASE_LABEL_SIZE = 10;
    private static final int BASE_TICK_SIZE = 9;

    private static final Paint[] ACADEMIC_COLORS = new Paint[]{
            new Color(0x4472C4), // steel blue
            new Color(0xED7D31), // rust orange
            new Color(0x70AD47), // olive green
            new Color(0xA5A5A5), // warm gray
            new Color(0xFFC000), // amber gold
            new Color(0x5B9BD5), // sky blue
            new Color(0x264478), // dark navy
            new Color(0x9B555B), // muted burgundy
    };

    private static final Color GRID_LINE_COLOR = new Color(0xE0E0E0);
    private static final Color PLOT_BG = Color.WHITE;

    // ---- 单例在常量之后初始化 ----

    private static StandardChartTheme theme = null;

    private static final GlobalTheme INSTANCE = new GlobalTheme();

    static {
        INSTANCE.init();
    }

    // ---- 实例字段 ----

    private double fontScale = 1.0;

    private GlobalTheme() {
    }

    private void init() {
        theme = new StandardChartTheme("AcademicTheme");

        // ---- 背景 ----
        theme.setPlotBackgroundPaint(PLOT_BG);
        theme.setChartBackgroundPaint(PLOT_BG);

        // ---- 网格线 ----
        theme.setRangeGridlinePaint(GRID_LINE_COLOR);
        theme.setDomainGridlinePaint(GRID_LINE_COLOR);

        // ---- 基准线 ----
        theme.setBaselinePaint(new Color(0x333333));

        // ---- 数据标签 ----
        theme.setItemLabelPaint(new Color(0x333333));

        // ---- 字体 ----
        applyFonts(1.0);
    }

    private void applyFonts(double scale) {
        if (theme == null) {
            return;
        }
        float titleSize = (float) (BASE_TITLE_SIZE * scale);
        float legendSize = (float) (BASE_LEGEND_SIZE * scale);
        float labelSize = (float) (BASE_LABEL_SIZE * scale);
        float tickSize = (float) (BASE_TICK_SIZE * scale);

        // 标题
        theme.setExtraLargeFont(new Font("SansSerif", Font.BOLD, Math.round(titleSize)));
        // 图例
        theme.setLargeFont(new Font("SansSerif", Font.PLAIN, Math.round(legendSize)));
        // 轴标签
        theme.setRegularFont(new Font("SansSerif", Font.PLAIN, Math.round(labelSize)));
        // 刻度标签
        theme.setSmallFont(new Font("SansSerif", Font.PLAIN, Math.round(tickSize)));
    }

    public void scaleFonts(double scale) {
        this.fontScale = Math.max(0.5, Math.min(scale, 3.0));
        applyFonts(this.fontScale);
    }

    public double getFontScale() {
        return fontScale;
    }

    private Paint[] getThemeColors() {
        Paint[] c = ACADEMIC_COLORS.clone();
        shuffleArray(c);
        return c;
    }

    /**
     * Fisher-Yates 洗牌算法
     */
    private static void shuffleArray(Paint[] array) {
        int n = array.length;
        Random rand = new Random();
        for (int i = n - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            Paint temp = array[i];
            array[i] = array[j];
            array[j] = temp;
        }
    }

    public static GlobalTheme getInstance() {
        return INSTANCE;
    }

    public void apply(JFreeChart chart) {
        theme.apply(chart);

        Plot plot = chart.getPlot();
        if (plot instanceof CategoryPlot) {
            applyCategoryColors(chart.getCategoryPlot());
        } else if (plot instanceof PiePlot) {
            applyPieSectionColors(chart);
        }

        if (isBarChart(chart)) {
            applySeriesColors(chart);
        } else if (isBubbleChart(chart)) {
            applyBubbleColors(chart);
        }

        chart.setBackgroundPaint(PLOT_BG);
        if (plot != null) {
            plot.setBackgroundPaint(PLOT_BG);
        }
    }

    public void refreshFonts(JFreeChart chart) {
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(theme.getExtraLargeFont());
        }
        if (chart.getLegend() != null) {
            chart.getLegend().setItemFont(theme.getLargeFont());
        }
        Plot plot = chart.getPlot();
        if (plot instanceof CategoryPlot cp) {
            if (cp.getDomainAxis() != null) {
                cp.getDomainAxis().setLabelFont(theme.getRegularFont());
                cp.getDomainAxis().setTickLabelFont(theme.getSmallFont());
            }
            if (cp.getRangeAxis() != null) {
                cp.getRangeAxis().setLabelFont(theme.getRegularFont());
                cp.getRangeAxis().setTickLabelFont(theme.getSmallFont());
            }
        } else if (plot instanceof PiePlot pp) {
            pp.setLabelFont(new Font("SansSerif", Font.PLAIN,
                    (int) Math.round(BASE_LABEL_SIZE * fontScale)));
        }
    }

    private void applyBubbleColors(JFreeChart chart) {
        XYPlot plot = (XYPlot) chart.getPlot();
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

        plot.setLabelFont(new Font("SansSerif", Font.PLAIN,
                (int) Math.round(BASE_LABEL_SIZE * fontScale)));
        plot.setLabelBackgroundPaint(new Color(255, 255, 255, 200));
        plot.setLabelOutlinePaint(null);
        plot.setLabelShadowPaint(null);

        plot.setSectionOutlinesVisible(false);
        plot.setShadowPaint(null);

        int count = plot.getDataset().getItemCount();
        Paint[] colors = ACADEMIC_COLORS;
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
        renderer.setDrawBarOutline(true);
        renderer.setSeriesOutlinePaint(0, new Color(0xDDDDDD));
        renderer.setBarPainter(new org.jfree.chart.renderer.category.StandardBarPainter());
    }

    private void applyCategoryColors(CategoryPlot plot) {
        DefaultDrawingSupplier drawingSupplier = new DefaultDrawingSupplier(
                ACADEMIC_COLORS,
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