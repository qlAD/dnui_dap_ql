package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.common.ExcelReader;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病 Excel 读取器，默认从 output/local_disease.xlsx 读取 LocalDisease 数据。
 */
public class LocalExcelDiseaseReader implements LocalDiseaseReader {

    private final String filePath;

    public LocalExcelDiseaseReader() {
        this.filePath = GlobalParameters.getOutputDir() + "/local_disease.xlsx";
    }

    public LocalExcelDiseaseReader(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<LocalDisease> read(HashMap<String, Object> params) {
        ExcelReader reader = new ExcelReader();
        HashMap<String, Object> map = new HashMap<>();
        map.put("POJO_CLASS", LocalDisease.class);
        return reader.read(filePath, map);
    }
}
