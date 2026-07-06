package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;

import java.util.List;

/**
 * 疾病数据写入器接口。
 */
public interface LocalDiseaseWriter {
    // 全量写入数据列表
    void write(List<LocalDisease> list);

    // 按 slug 更新单条记录
    default void update(String slug, LocalDisease updated) {
        throw new UnsupportedOperationException("update not implemented");
    }
}
