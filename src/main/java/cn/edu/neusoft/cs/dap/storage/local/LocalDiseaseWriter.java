package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;

import java.util.List;

/**
 * 疾病数据写入器接口。
 */
public interface LocalDiseaseWriter {
    void write(List<LocalDisease> list);
}
