package cn.edu.neusoft.cs.dap.preprocessing.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;

import java.util.HashMap;
import java.util.List;

/**
 * 疾病数据读取器接口。
 */
public interface HaodfDiseaseReader {
    List<HaodfDisease> read(HashMap<String, Object> params);
}
