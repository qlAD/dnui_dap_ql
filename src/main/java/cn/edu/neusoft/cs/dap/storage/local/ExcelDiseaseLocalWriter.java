package cn.edu.neusoft.cs.dap.storage.local;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.edu.neusoft.cs.dap.acquistion.local.DiseaseLocal;
import cn.edu.neusoft.cs.dap.common.GlobalParameters;
import org.apache.poi.ss.usermodel.Workbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * DiseaseLocal Excel 写入器。
 */
public class ExcelDiseaseLocalWriter implements DiseaseLocalWriter {

    private final Class<?> entityClass;
    private final String fileName;

    /**
     * 无参构造，默认写入 DiseaseLocal 类型到 local_disease.xlsx。
     */
    public ExcelDiseaseLocalWriter() {
        this(DiseaseLocal.class, "local_disease.xlsx");
    }

    public ExcelDiseaseLocalWriter(Class<?> entityClass, String fileName) {
        this.entityClass = entityClass;
        this.fileName = fileName;
    }

    @Override
    public void write(List<DiseaseLocal> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        ExportParams params = new ExportParams(null, "sheet1");
        writeExcel(file, list, params);
    }

    private void writeExcel(File file, List<DiseaseLocal> list, ExportParams params) {
        List<DiseaseLocal> copy = new ArrayList<>(list);
        try (Workbook workbook = ExcelExportUtil.exportExcel(params, entityClass, copy);
             FileOutputStream fos = new FileOutputStream(file)) {
            workbook.write(fos);
        } catch (Exception e) {
            throw new RuntimeException("Excel 写入失败: " + file.getAbsolutePath(), e);
        }
    }
}
