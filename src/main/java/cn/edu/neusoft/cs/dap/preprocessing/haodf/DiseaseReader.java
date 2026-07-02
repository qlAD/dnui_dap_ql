package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquistion.haodf.Disease;

import java.util.HashMap;
import java.util.List;

/**
 * 疾病数据读取器接口。
 */
public interface DiseaseReader {
    List<Disease> read(HashMap<String, Object> params);
}
