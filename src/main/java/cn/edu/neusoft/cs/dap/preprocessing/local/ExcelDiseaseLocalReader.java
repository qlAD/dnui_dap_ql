package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquistion.local.DiseaseLocal;
import cn.edu.neusoft.cs.dap.common.ExcelReader;
import cn.edu.neusoft.cs.dap.common.GlobalParameters;

import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病 Excel 读取器，默认从 output/local_disease.xlsx 读取 DiseaseLocal 数据。
 */
public class ExcelDiseaseLocalReader implements DiseaseLocalReader {

    private final String filePath;

    public ExcelDiseaseLocalReader() {
        this.filePath = GlobalParameters.getOutputDir() + "/local_disease.xlsx";
    }

    public ExcelDiseaseLocalReader(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<DiseaseLocal> read(HashMap<String, Object> params) {
        ExcelReader reader = new ExcelReader();
        HashMap<String, Object> map = new HashMap<>();
        map.put("POJO_CLASS", DiseaseLocal.class);
        return reader.read(filePath, map);
    }
}
