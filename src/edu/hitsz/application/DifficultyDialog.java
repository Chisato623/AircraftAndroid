package edu.hitsz.application;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 难度选择对话框，深色主题卡片式 UI
 * @author hitsz
 */
public class DifficultyDialog extends JDialog {

    private int selectedDifficulty = 1; // 默认中等

    public DifficultyDialog(JFrame parent) {
        super(parent, "Aircraft War - 难度选择", true);
        setSize(400, 400);
        setResizable(false);
        setLocationRelativeTo(parent);

        // 主面板：深色背景
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // 深色渐变背景
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gradient = new GradientPaint(
                        0, 0, new Color(13, 17, 23),
                        0, getHeight(), new Color(23, 27, 33)
                );
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());

                // 绘制装饰性星空圆点
                g2d.setColor(new Color(255, 255, 255, 40));
                int[][] stars = {
                        {50, 80}, {350, 60}, {100, 200}, {300, 150},
                        {80, 320}, {320, 300}, {30, 350}, {370, 250},
                        {150, 50}, {250, 350}, {200, 100}
                };
                for (int[] star : stars) {
                    g2d.fillOval(star[0], star[1], 3, 3);
                }
            }
        };
        mainPanel.setBorder(new EmptyBorder(20, 30, 20, 30));
        setContentPane(mainPanel);

        // 标题
        JLabel titleLabel = new JLabel("⚔  AIRCRAFT WAR  ⚔", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("— 选择难度 —", SwingConstants.CENTER);
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(180, 180, 180));

        JPanel titlePanel = new JPanel(new BorderLayout(0, 8));
        titlePanel.setOpaque(false);
        titlePanel.add(titleLabel, BorderLayout.CENTER);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);
        titlePanel.setBorder(new EmptyBorder(20, 0, 20, 0));
        mainPanel.add(titlePanel, BorderLayout.NORTH);

        // 按钮面板
        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 0, 12));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(new EmptyBorder(10, 40, 10, 40));

        JButton easyBtn = createDifficultyButton("SIMPLE", new Color(64, 200, 64),
                "No Boss — difficulty stays constant");
        JButton mediumBtn = createDifficultyButton("MEDIUM", new Color(64, 160, 230),
                "Boss fixed HP — enemy stats scale over time");
        JButton hardBtn = createDifficultyButton("HARD", new Color(230, 80, 64),
                "Boss +250 HP each — full stats scale over time");

        easyBtn.addActionListener(e -> {
            selectedDifficulty = 0;
            dispose();
        });
        mediumBtn.addActionListener(e -> {
            selectedDifficulty = 1;
            dispose();
        });
        hardBtn.addActionListener(e -> {
            selectedDifficulty = 2;
            dispose();
        });

        buttonPanel.add(easyBtn);
        buttonPanel.add(mediumBtn);
        buttonPanel.add(hardBtn);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        // 底部信息
        JLabel footerLabel = new JLabel("v1.0  |  hitsz © 2024", SwingConstants.CENTER);
        footerLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footerLabel.setForeground(new Color(120, 120, 120));
        footerLabel.setBorder(new EmptyBorder(15, 0, 5, 0));
        mainPanel.add(footerLabel, BorderLayout.SOUTH);
    }

    /**
     * 创建统一风格的美化按钮
     */
    private JButton createDifficultyButton(String text, Color color, String description) {
        JButton button = new JButton();
        button.setLayout(new BorderLayout());
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(280, 70));

        // 主标题
        JLabel textLabel = new JLabel(text, SwingConstants.CENTER);
        textLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        textLabel.setForeground(Color.WHITE);

        // 副标题（描述）
        JLabel descLabel = new JLabel(description, SwingConstants.CENTER);
        descLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        descLabel.setForeground(new Color(200, 200, 200));

        JPanel contentPanel = new JPanel(new BorderLayout(0, 2));
        contentPanel.setOpaque(false);
        contentPanel.add(textLabel, BorderLayout.CENTER);
        contentPanel.add(descLabel, BorderLayout.SOUTH);
        button.add(contentPanel, BorderLayout.CENTER);

        // 按钮背景绘制
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                AbstractButton b = (AbstractButton) c;
                int w = b.getWidth();
                int h = b.getHeight();
                boolean hovered = b.getModel().isRollover();
                boolean pressed = b.getModel().isPressed();

                // 背景圆角矩形
                if (pressed) {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 180));
                } else if (hovered) {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 140));
                } else {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
                }
                g2d.fillRoundRect(2, 2, w - 4, h - 4, 12, 12);

                // 边框
                if (hovered) {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
                } else {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
                }
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawRoundRect(2, 2, w - 4, h - 4, 12, 12);

                g2d.dispose();
                super.paint(g, c);
            }
        });

        return button;
    }

    /**
     * 获取玩家选择的难度
     * @return 0=简单, 1=中等, 2=困难, -1=关闭窗口
     */
    public int getSelectedDifficulty() {
        return selectedDifficulty;
    }

    /**
     * 显示对话框并返回选择的难度
     */
    public static int showDialog(JFrame parent) {
        DifficultyDialog dialog = new DifficultyDialog(parent);
        dialog.setVisible(true);
        return dialog.getSelectedDifficulty();
    }
}