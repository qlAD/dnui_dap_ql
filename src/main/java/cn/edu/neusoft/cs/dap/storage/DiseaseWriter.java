package cn.edu.neusoft.cs.dap.storage;

import cn.edu.neusoft.cs.dap.acquistion.Disease;

import java.util.List;

/** 疾病数据写入器 */
public interface DiseaseWriter {
    void write(List<Disease> list);
}
