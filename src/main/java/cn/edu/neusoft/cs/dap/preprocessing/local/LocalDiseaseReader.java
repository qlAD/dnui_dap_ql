package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;

import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病数据读取器接口。
 */
public interface LocalDiseaseReader {
    List<LocalDisease> read(HashMap<String, Object> params);
}
