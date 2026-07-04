package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;
import cn.edu.neusoft.cs.common.ExcelReader;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.util.HashMap;
import java.util.List;

/**
 * 疾病 Excel 读取器，默认从 output/haodf_disease.xlsx 读取 HaodfDisease 数据。
 */
public class HaodfExcelDiseaseReader implements HaodfDiseaseReader {

    private final String filePath;

    public HaodfExcelDiseaseReader() {
        this.filePath = GlobalParameters.getOutputDir() + "/haodf_disease.xlsx";
    }

    public HaodfExcelDiseaseReader(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<HaodfDisease> read(HashMap<String, Object> params) {
        ExcelReader reader = new ExcelReader();
        HashMap<String, Object> map = new HashMap<>();
        map.put("POJO_CLASS", HaodfDisease.class);
        return reader.read(filePath, map);
    }
}
