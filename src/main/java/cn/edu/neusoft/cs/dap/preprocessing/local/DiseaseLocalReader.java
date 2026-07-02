package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquistion.local.DiseaseLocal;

import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病数据读取器接口。
 */
public interface DiseaseLocalReader {
    List<DiseaseLocal> read(HashMap<String, Object> params);
}
