package cn.edu.neusoft.cs.dap.visualization.common;

import cn.edu.neusoft.cs.common.GlobalTheme;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * 仪表盘基类 —— 提供 CardLayout 视图切换、轮播大图、键盘导航
 */
public abstract class BaseChartFrame {

    private static final double REF_WIDTH = 700.0;
    private static final double REF_HEIGHT = 500.0;

    private ChartPanel[] chartPanels;

    // ---- 视图切换 ----
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private JPanel dashboardPanel;
    private JPanel carouselPanel;
    private JFrame frame;

    // ---- 轮播状态 ----
    private ChartPanel carouselChartPanel;
    private int currentCarouselIndex = 0;
    private JLabel positionIndicator;
    private JFreeChart[] charts;

    // ---- 子类钩子 ----
    protected abstract String getWindowTitle();
    protected abstract boolean[] getLegendConfig();
    protected abstract JFreeChart[] createCharts();

    /**
     * 启动仪表盘窗口。
     */
    protected void launch() {
        charts = createCharts();

        dashboardPanel = buildDashboardPanel();
        carouselPanel = buildCarouselPanel();

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.add(dashboardPanel, "dashboard");
        mainPanel.add(carouselPanel, "carousel");

        frame = new JFrame(getWindowTitle());
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(mainPanel);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setMinimumSize(new Dimension(1024, 700));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel buildDashboardPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 3));

        chartPanels = new ChartPanel[6];
        boolean[] hideLegend = getLegendConfig();

        for (int i = 0; i < 6; i++) {
            chartPanels[i] = createChartPanel(charts[i], hideLegend[i]);
            panel.add(chartPanels[i]);
        }

        chartPanels[0].addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                resizeFonts(e.getComponent());
            }

            @Override
            public void componentShown(ComponentEvent e) {
                resizeFonts(e.getComponent());
            }
        });

        addClickToSwitchListeners();
        return panel;
    }

    private JPanel buildCarouselPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        carouselChartPanel = new ChartPanel(charts[0]);
        carouselChartPanel.setMinimumDrawWidth(0);
        carouselChartPanel.setMinimumDrawHeight(0);
        carouselChartPanel.setMaximumDrawWidth(Integer.MAX_VALUE);
        carouselChartPanel.setMaximumDrawHeight(Integer.MAX_VALUE);
        panel.add(carouselChartPanel, BorderLayout.CENTER);

        carouselChartPanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                resizeFonts(e.getComponent());
            }

            @Override
            public void componentShown(ComponentEvent e) {
                resizeFonts(e.getComponent());
            }
        });

        JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8));

        JButton backButton = new JButton("← 返回仪表盘");
        backButton.setFont(new Font("SansSerif", Font.PLAIN, 14));
        backButton.addActionListener(e -> switchToDashboard());
        controlBar.add(backButton);

        positionIndicator = new JLabel("1 / 6");
        positionIndicator.setFont(new Font("SansSerif", Font.BOLD, 16));
        controlBar.add(positionIndicator);

        JButton prevButton = new JButton("◀");
        prevButton.setFont(new Font("SansSerif", Font.BOLD, 18));
        prevButton.addActionListener(e -> navigateCarousel(-1));
        controlBar.add(prevButton);

        JButton nextButton = new JButton("▶");
        nextButton.setFont(new Font("SansSerif", Font.BOLD, 18));
        nextButton.addActionListener(e -> navigateCarousel(1));
        controlBar.add(nextButton);

        panel.add(controlBar, BorderLayout.NORTH);

        addCarouselKeyboardNavigation(panel);
        return panel;
    }

    private void addClickToSwitchListeners() {
        for (int i = 0; i < chartPanels.length; i++) {
            final int index = i;
            chartPanels[i].addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        switchToCarousel(index);
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    chartPanels[index].setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    chartPanels[index].setCursor(Cursor.getDefaultCursor());
                }
            });
        }
    }

    private void addCarouselKeyboardNavigation(JPanel panel) {
        InputMap inputMap = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap actionMap = panel.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prevSlide");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "nextSlide");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "backToDashboard");

        actionMap.put("prevSlide", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                navigateCarousel(-1);
            }
        });
        actionMap.put("nextSlide", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                navigateCarousel(1);
            }
        });
        actionMap.put("backToDashboard", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                switchToDashboard();
            }
        });
    }

    private void switchToCarousel(int startIndex) {
        currentCarouselIndex = Math.max(0, Math.min(startIndex, charts.length - 1));

        carouselChartPanel.setChart(charts[currentCarouselIndex]);
        positionIndicator.setText((currentCarouselIndex + 1) + " / " + charts.length);

        var title = charts[currentCarouselIndex].getTitle();
        if (title != null) {
            frame.setTitle(title.getText());
        }

        GlobalTheme.getInstance().refreshFonts(charts[currentCarouselIndex]);

        cardLayout.show(mainPanel, "carousel");
        carouselChartPanel.setFocusable(true);
        carouselChartPanel.requestFocusInWindow();
    }

    private void switchToDashboard() {
        frame.setTitle(getWindowTitle());
        cardLayout.show(mainPanel, "dashboard");
        chartPanels[0].requestFocusInWindow();
    }

    private void navigateCarousel(int direction) {
        int newIndex = (currentCarouselIndex + direction + charts.length) % charts.length;
        if (newIndex == currentCarouselIndex) {
            return;
        }

        currentCarouselIndex = newIndex;
        carouselChartPanel.setChart(charts[currentCarouselIndex]);
        positionIndicator.setText((currentCarouselIndex + 1) + " / " + charts.length);

        var title = charts[currentCarouselIndex].getTitle();
        if (title != null) {
            frame.setTitle(title.getText());
        }

        GlobalTheme.getInstance().refreshFonts(charts[currentCarouselIndex]);
    }

    private static ChartPanel createChartPanel(JFreeChart chart, boolean hideLegend) {
        if (hideLegend) {
            chart.getLegend().setVisible(false);
        }
        ChartPanel panel = new ChartPanel(chart);
        panel.setMinimumDrawWidth(0);
        panel.setMinimumDrawHeight(0);
        panel.setMaximumDrawWidth(Integer.MAX_VALUE);
        panel.setMaximumDrawHeight(Integer.MAX_VALUE);
        return panel;
    }

    private void resizeFonts(Component comp) {
        int w = comp.getWidth();
        int h = comp.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        double wScale = w / REF_WIDTH;
        double hScale = h / REF_HEIGHT;
        double scale = Math.max(0.5, Math.min(Math.min(wScale, hScale), 3.0));

        GlobalTheme theme = GlobalTheme.getInstance();

        double prev = theme.getFontScale();
        if (Math.abs(prev - scale) < 0.05) {
            return;
        }

        theme.scaleFonts(scale);

        for (ChartPanel panel : chartPanels) {
            if (panel != null && panel.getChart() != null) {
                theme.refreshFonts(panel.getChart());
            }
        }
        if (carouselChartPanel != null && carouselChartPanel.getChart() != null) {
            theme.refreshFonts(carouselChartPanel.getChart());
        }

        if (chartPanels.length > 0 && chartPanels[0] != null) {
            chartPanels[0].getParent().repaint();
        }
        if (carouselChartPanel != null && carouselChartPanel.getParent() != null) {
            carouselChartPanel.getParent().repaint();
        }
    }
}
