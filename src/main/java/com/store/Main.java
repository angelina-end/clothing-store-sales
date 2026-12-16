package com.store;

import com.store.dao.*;
import com.store.exception.AppException;
import com.store.service.*;
import com.store.ui.LoginFrame;
import com.store.ui.MainFrame;
import com.store.util.DatabaseInitializer;

import javax.swing.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Точка входа. Ручной DI через конструкторы. */
public class Main {

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    //Logger — логгер для записи сообщений (ошибок, предупреждений) в консоль/лог.

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> showFatal(e));
//Глобальный обработчик необработанных исключений:
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            LOG.log(Level.WARNING, "Системная тема недоступна", e);
        }//Установка системной темы оформления Swing
        DatabaseInitializer.initialize();// создание бд

        UserDao userDao = new JdbcUserDao();
        BrandDao brandDao = new JdbcBrandDao();
        ProductDao productDao = new JdbcProductDao();
        SaleDao saleDao = new JdbcSaleDao();

        AuthService authService = new AuthServiceImpl(userDao);
        ProductService productService = new ProductServiceImpl(productDao, brandDao, authService);
        SaleService saleService = new SaleServiceImpl(saleDao, productDao, authService, new JdbcTransactionManager());
        ReportExportService exportService = new ReportExportServiceImpl();
//создаются реализации DAO и сервисов, зависимости передаются в конструкторы:
        SwingUtilities.invokeLater(() -> showLogin(authService, productService, saleService, exportService));
    }//запускает создание/показ окон в потоке событий Swing

    private static void showLogin(AuthService auth, ProductService products,
                                  SaleService sales, ReportExportService export) {
        new LoginFrame(auth, () -> new MainFrame(auth, products, sales, export,
                () -> showLogin(auth, products, sales, export)).setVisible(true)).setVisible(true);
    }
//создаёт и показывает окно входа LoginFrame.
    private static void showFatal(Throwable e) {
        LOG.log(Level.SEVERE, "Необработанная ошибка", e);
        String message = e instanceof AppException ? e.getMessage() : "Непредвиденная ошибка приложения";
        JOptionPane.showMessageDialog(null, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}//запись ошибок в лог
