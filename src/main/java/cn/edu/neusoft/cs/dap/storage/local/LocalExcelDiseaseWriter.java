package cn.edu.neusoft.cs.dap.storage.local;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalExcelDiseaseReader;
import cn.edu.neusoft.cs.common.GlobalParameters;
import org.apache.poi.ss.usermodel.Workbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * LocalDisease Excel 写入器。
 */
public class LocalExcelDiseaseWriter implements LocalDiseaseWriter {

    private static final Logger log = LoggerFactory.getLogger(LocalExcelDiseaseWriter.class);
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
    public void update(String slug, LocalDisease updated) {
        LocalExcelDiseaseReader reader = new LocalExcelDiseaseReader(fileName);
        List<LocalDisease> list = reader.read(new HashMap<>());
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (slug.equals(list.get(i).getDiseaseSlug())) {
                list.set(i, updated);
                found = true;
                break;
            }
        }
        if (found) {
            write(list);
            log.info("Excel 更新完成: slug={}", slug);
        } else {
            log.warn("Excel 更新未找到: slug={}", slug);
        }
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
