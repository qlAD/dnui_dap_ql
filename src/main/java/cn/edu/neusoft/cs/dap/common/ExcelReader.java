package cn.edu.neusoft.cs.dap.common;

import cn.afterturn.easypoi.excel.ExcelImportUtil;
import cn.afterturn.easypoi.excel.entity.ImportParams;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.List;

/**
 * Excel 读取工具，基于 easypoi 将 Excel 文件映射为 POJO 列表。
 */
public class ExcelReader {

    /**
     * 读取 Excel 文件并返回 POJO 列表。
     *
     * @param filePath Excel 文件路径
     * @param params   参数 Map，须包含 key "POJO_CLASS"，值为目标实体类的 Class 对象
     * @param <T>      实体类型
     * @return POJO 列表
     */
    @SuppressWarnings("unchecked")
    public <T> List<T> read(String filePath, HashMap<String, Object> params) {
        Class<T> pojoClass = (Class<T>) params.get("POJO_CLASS");
        if (pojoClass == null) {
            throw new IllegalArgumentException("params 中缺少 POJO_CLASS");
        }

        File file = new File(filePath);
        if (!file.exists()) {
            throw new IllegalArgumentException("Excel 文件不存在: " + filePath);
        }

        ImportParams importParams = new ImportParams();
        importParams.setHeadRows(1);

        try (FileInputStream fis = new FileInputStream(file)) {
            return ExcelImportUtil.importExcel(fis, pojoClass, importParams);
        } catch (Exception e) {
            throw new RuntimeException("Excel 读取失败: " + filePath, e);
        }
    }
}
