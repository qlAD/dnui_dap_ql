package cn.edu.neusoft.cs.dap.storage.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;

import java.util.List;

/** 疾病数据写入器 */
public interface HaodfDiseaseWriter {
    void write(List<HaodfDisease> list);
}
