package cn.edu.neusoft.cs.dap.acquistion;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import org.apache.poi.ss.usermodel.Workbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 疾病数据 Excel 导出工具。
 */
public final class DiseaseExcelExporter {

    private static final Logger logger = LoggerFactory.getLogger(DiseaseExcelExporter.class);

    private DiseaseExcelExporter() {
    }

    public static void export(Collection<Disease> diseases) {
        List<Disease> snapshot = new ArrayList<>(diseases);
        if (snapshot.isEmpty()) {
            System.out.println("没有爬取到任何疾病数据，跳过 Excel 导出");
            return;
        }
        int totalCount = snapshot.size();
        String fileName = "好大夫疾病四级分类数据.xlsx";
        Workbook workbook = ExcelExportUtil.exportExcel(
                new ExportParams("好大夫疾病数据", "疾病"), Disease.class, snapshot);
        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            workbook.write(fos);
            System.out.println("已导出 " + totalCount + " 条疾病数据到: " + fileName);
        } catch (IOException e) {
            logger.error("Excel 导出失败", e);
        }
    }
}
