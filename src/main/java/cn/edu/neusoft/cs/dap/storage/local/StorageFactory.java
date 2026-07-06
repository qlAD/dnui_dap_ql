package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 存储工厂：根据配置选择对应的 Writer 实现。
 */
@Component
public class StorageFactory {

    private static final Logger log = LoggerFactory.getLogger(StorageFactory.class);

    @Value("${storage.type:excel}")
    private String storageType;

    /**
     * 根据配置写入数据列表。
     */
    public void write(List<LocalDisease> list) {
        if (list == null || list.isEmpty()) {
            log.warn("没有数据需要写入");
            return;
        }

        switch (storageType.toLowerCase()) {
            case "csv" -> {
                new LocalCSVDiseaseWriter("local_disease.csv").write(list);
                log.info("CSV 写入完成");
            }
            case "sqlite" -> {
                new LocalSqliteDiseaseWriter().write(list);
                log.info("SQLite 写入完成");
            }
            default -> {
                new LocalExcelDiseaseWriter(LocalDisease.class, "local_disease.xlsx").write(list);
                log.info("Excel 写入完成");
            }
        }
    }
}
