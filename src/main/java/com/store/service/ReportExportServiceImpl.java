package com.store.service;

import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.exception.AppException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Экспорт отчётов в CSV (UTF-8 BOM) и XLSX (Apache POI).
 */
public class ReportExportServiceImpl implements ReportExportService {

    public Path exportSalesByDayCsv(List<SalesByDayRow> data, Path target) {
        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM for Excel строка ниже для рус букв
        sb.append('\ufeff');
        sb.append("Дата;Количество продаж;Сумма\n");
        for (SalesByDayRow row : data) {
            sb.append(escapeCsv(row.day() == null ? "" : row.day().toString())).append(';')
                    .append(row.salesCount()).append(';')
                    .append(escapeCsv(formatMoney(row.total()))).append('\n');
        }
        return writeText(target, sb.toString());// путь к файлу и текст
    }

    public Path exportTopProductsCsv(List<TopProductRow> data, Path target) {
        StringBuilder sb = new StringBuilder();//создаёт новый пустой объект для многократной записи
        sb.append('\ufeff');
        sb.append("Товар;Бренд;Продано шт;Выручка\n");
        for (TopProductRow row : data) {
            sb.append(escapeCsv(row.productName())).append(';')
                    .append(escapeCsv(row.brandName())).append(';')
                    .append(escapeCsv(String.valueOf(row.quantity()))).append(';')
                    .append(escapeCsv(formatMoney(row.revenue()))).append('\n');
        }
        return writeText(target, sb.toString());
    }

    public Path exportSalesByBrandXlsx(List<BrandSalesRow> data, Path target) {
        try (Workbook wb = new XSSFWorkbook()) {// эксель книга
            Sheet sheet = wb.createSheet("Продажи по брендам");
            CellStyle headerStyle = wb.createCellStyle();// описание шрифта стиль ячеек жирный шрифт-стиль
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            Row header = sheet.createRow(0);//1 строка
            String[] cols = {"Бренд", "Продано шт", "Выручка"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = header.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            int r = 1;
            for (BrandSalesRow row : data) {// по каждой строке отчета
                Row excelRow = sheet.createRow(r++);
                excelRow.createCell(0).setCellValue(row.brandName());
                excelRow.createCell(1).setCellValue(row.quantity());
                // double только для ячейки Excel (API POI), расчёты ведутся в BigDecimal
                excelRow.createCell(2).setCellValue(row.revenue().doubleValue());
            }
            for (int i = 0; i < 3; i++) {// ширина колонки под слодержимое
                sheet.autoSizeColumn(i);
            }
            Files.createDirectories(target.toAbsolutePath().getParent());// открывает родительскую папку (нет создает )
            try (OutputStream os = Files.newOutputStream(target)) {// открывает поток для записи
                wb.write(os);
            }
            return target;
        } catch (IOException e) {
            throw new AppException("Ошибка экспорта XLSX: " + e.getMessage(), e);
        }
    }

    private Path writeText(Path target, String content) {// вспомогательный метод для записи
        try {
            Files.createDirectories(target.getParent() != null ? target.getParent() : Path.of("."));
            Files.writeString(target, content, StandardCharsets.UTF_8);
            return target;
        } catch (IOException e) {
            throw new AppException("Ошибка записи файла: " + e.getMessage(), e);
        }
    }

    private String formatMoney(BigDecimal value) {
        return value.toPlainString().replace('.', ',');
    }
// из точки в запятую для денег
    private String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(";") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
//экранирует значение для CSV, чтобы разделители/кавычки/переводы
// строк внутри значения не сломали структуру файла.