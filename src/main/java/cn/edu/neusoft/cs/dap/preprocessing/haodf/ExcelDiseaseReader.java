package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquistion.haodf.Disease;
import cn.edu.neusoft.cs.dap.common.ExcelReader;
import cn.edu.neusoft.cs.dap.common.GlobalParameters;

import java.util.HashMap;
import java.util.List;

/**
 * 疾病 Excel 读取器，默认从 output/haodf_disease.xlsx 读取 Disease 数据。
 */
public class ExcelDiseaseReader implements DiseaseReader {

    private final String filePath;

    public ExcelDiseaseReader() {
        this.filePath = GlobalParameters.getOutputDir() + "/haodf_disease.xlsx";
    }

    public ExcelDiseaseReader(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<Disease> read(HashMap<String, Object> params) {
        ExcelReader reader = new ExcelReader();
        HashMap<String, Object> map = new HashMap<>();
        map.put("POJO_CLASS", Disease.class);
        return reader.read(filePath, map);
    }
}
