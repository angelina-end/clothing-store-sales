package com.store.ui;

import com.store.exception.AppException;
import com.store.service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final Runnable onSuccess;

    public LoginFrame(AuthService authService, Runnable onSuccess) {
        this.authService = authService;
        this.onSuccess = onSuccess;
        setTitle("Fashion Store — Вход");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(480, 560);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(UiTheme.BG);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);
        root.setBorder(new EmptyBorder(28, 36, 28, 36));

        // Header
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel("👗", SwingConstants.CENTER);
        logo.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 42));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel brand = new JLabel("Fashion Store", SwingConstants.CENTER);
        brand.setFont(UiTheme.font(26, Font.BOLD));
        brand.setForeground(UiTheme.TEXT);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Учёт продаж одежды и обуви", SwingConstants.CENTER);
        subtitle.setFont(UiTheme.font(13, Font.PLAIN));
        subtitle.setForeground(UiTheme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(logo);
        header.add(Box.createVerticalStrut(8));
        header.add(brand);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        // Card
        JPanel card = UiTheme.cardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1;

        JLabel formTitle = new JLabel("Вход в систему");
        formTitle.setFont(UiTheme.font(16, Font.BOLD));
        formTitle.setForeground(UiTheme.TEXT);
        gbc.gridy = 0;
        card.add(formTitle, gbc);

        gbc.gridy = 1;
        card.add(UiTheme.mutedLabel("Логин"), gbc);
        JTextField loginField = UiTheme.field(20);
        gbc.gridy = 2;
        card.add(loginField, gbc);

        gbc.gridy = 3;
        card.add(UiTheme.mutedLabel("Пароль"), gbc);
        JPasswordField passField = UiTheme.passwordField(20);
        gbc.gridy = 4;
        card.add(passField, gbc);

        JButton loginBtn = UiTheme.primaryButton("Войти →");
        loginBtn.setPreferredSize(new Dimension(0, 42));
        gbc.gridy = 5;
        gbc.insets = new Insets(16, 4, 6, 4);
        card.add(loginBtn, gbc);

        loginBtn.addActionListener(e -> doLogin(loginField, passField));
        passField.addActionListener(e -> doLogin(loginField, passField));
        getRootPane().setDefaultButton(loginBtn);

        root.add(header, BorderLayout.NORTH);
        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setOpaque(false);
        centerWrap.setBorder(new EmptyBorder(24, 0, 0, 0));
        centerWrap.add(card, BorderLayout.CENTER);
        root.add(centerWrap, BorderLayout.CENTER);

        add(root);
    }

    private void doLogin(JTextField loginField, JPasswordField passField) {
        try {
            authService.login(loginField.getText(), new String(passField.getPassword()));// с сервисом
            dispose();
            onSuccess.run();
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка входа", JOptionPane.ERROR_MESSAGE);
        }
    }
}
