package cn.edu.neusoft.cs.dap.storage.haodf;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;
import org.apache.poi.ss.usermodel.Workbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.List;

/**
 * Excel 疾病数据写入器。
 */
public class HaodfExcelDiseaseWriter implements HaodfDiseaseWriter {

    private final Class<?> entityClass;
    private final String fileName;

    public HaodfExcelDiseaseWriter(Class<?> entityClass, String fileName) {
        this.entityClass = entityClass;
        this.fileName = fileName;
    }

    /**
     * 无参构造，默认写入 HaodfDisease 类型到 haodf_disease.xlsx。
     */
    public HaodfExcelDiseaseWriter() {
        this(HaodfDisease.class, "haodf_disease.xlsx");
    }

    @Override
    public void write(List<HaodfDisease> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        ExportParams params = new ExportParams(null, "sheet1");
        try {
            writeExcel(file, list, params);
        } catch (Exception e) {
            throw new RuntimeException("Excel 写入失败: " + file.getAbsolutePath(), e);
        }
    }

    private void writeExcel(File file, List<?> list, ExportParams params) throws Exception {
        List<?> copy = new java.util.ArrayList<>(list);
        Workbook workbook = ExcelExportUtil.exportExcel(params, entityClass, copy);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            workbook.write(fos);
        }
        workbook.close();
    }

    /**
     * 覆写 Excel 文件。
     */
    public void update(List<HaodfDisease> list, HashMap<String, Object> params) {
        write(list);
    }
}
