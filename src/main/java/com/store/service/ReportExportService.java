package com.store.service;

import com.store.dto.BrandSalesRow;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import java.nio.file.Path;
import java.util.List;

public interface ReportExportService {
    Path exportSalesByDayCsv(List<SalesByDayRow> data, Path target);

    Path exportTopProductsCsv(List<TopProductRow> data, Path target);

    Path exportSalesByBrandXlsx(List<BrandSalesRow> data, Path target);
}
