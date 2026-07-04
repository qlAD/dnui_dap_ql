package cn.edu.neusoft.cs.dap.storage.local;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;
import org.apache.poi.ss.usermodel.Workbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * LocalDisease Excel 写入器。
 */
public class LocalExcelDiseaseWriter implements LocalDiseaseWriter {

    private final Class<?> entityClass;
    private final String fileName;

    /**
     * 无参构造，默认写入 LocalDisease 类型到 local_disease.xlsx。
     */
    public LocalExcelDiseaseWriter() {
        this(LocalDisease.class, "local_disease.xlsx");
    }

    public LocalExcelDiseaseWriter(Class<?> entityClass, String fileName) {
        this.entityClass = entityClass;
        this.fileName = fileName;
    }

    @Override
    public void write(List<LocalDisease> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        ExportParams params = new ExportParams(null, "sheet1");
        writeExcel(file, list, params);
    }

    private void writeExcel(File file, List<LocalDisease> list, ExportParams params) {
        List<LocalDisease> copy = new ArrayList<>(list);
        try (Workbook workbook = ExcelExportUtil.exportExcel(params, entityClass, copy);
             FileOutputStream fos = new FileOutputStream(file)) {
            workbook.write(fos);
        } catch (Exception e) {
            throw new RuntimeException("Excel 写入失败: " + file.getAbsolutePath(), e);
        }
    }
}
