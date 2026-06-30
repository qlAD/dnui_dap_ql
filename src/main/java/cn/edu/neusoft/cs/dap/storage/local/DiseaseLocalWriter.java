package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquistion.local.DiseaseLocal;

import java.util.List;

/**
 * 疾病数据写入器接口。
 */
public interface DiseaseLocalWriter {
    void write(List<DiseaseLocal> list);
}
