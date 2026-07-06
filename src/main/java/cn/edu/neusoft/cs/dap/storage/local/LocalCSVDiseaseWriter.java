package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.dap.preprocessing.local.LocalCSVDiseaseReader;
import cn.edu.neusoft.cs.common.GlobalParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;

/**
 * LocalDisease CSV 写入器。
 */
public class LocalCSVDiseaseWriter implements LocalDiseaseWriter {

    private static final Logger log = LoggerFactory.getLogger(LocalCSVDiseaseWriter.class);
    private final String fileName;

    public LocalCSVDiseaseWriter(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void update(String slug, LocalDisease updated) {
        LocalCSVDiseaseReader reader = new LocalCSVDiseaseReader(fileName);
        List<LocalDisease> list = reader.read(new HashMap<>());
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (slug.equals(list.get(i).getDiseaseSlug())) {
                list.set(i, updated);
                found = true;
                break;
            }
        }
        if (found) {
            write(list);
            log.info("CSV 更新完成: slug={}", slug);
        } else {
            log.warn("CSV 更新未找到: slug={}", slug);
        }
    }

    @Override
    public void write(List<LocalDisease> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        try {
            writeCsv(file, list);
        } catch (IOException e) {
            throw new RuntimeException("CSV 写入失败: " + file.getAbsolutePath(), e);
        }
    }

    private void writeCsv(File file, List<LocalDisease> list) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write('﻿');
            for (LocalDisease d : list) {
                writer.write(toCsvLine(d));
                writer.newLine();
            }
        }
    }

    private String toCsvLine(LocalDisease d) {
        return csv(d.getId()) + ","
                + csv(d.getCategoryLevel1Name()) + ","
                + csv(d.getCategoryLevel2Name()) + ","
                + csv(d.getDiseaseName()) + ","
                + csv(d.getDiseaseSlug()) + ","
                + csv(d.getDesc()) + ","
                + csv(d.getCause()) + ","
                + csv(d.getPrevent()) + ","
                + csv(d.getSymptom()) + ","
                + csv(d.getCureDepartment()) + ","
                + csv(d.getCureWay()) + ","
                + csv(d.getCureLasttime()) + ","
                + csv(d.getCuredProb()) + ","
                + csv(d.getCostMoney()) + ","
                + csv(d.getCheck()) + ","
                + csv(d.getRecommandDrug()) + ","
                + csv(d.getAcompany()) + ","
                + csv(d.getYibaoStatus()) + ","
                + csv(d.getGetProb()) + ","
                + csv(d.getGetWay()) + ","
                + d.getPossibleDeath() + ","
                + d.getRelatedToSmoking() + ","
                + d.getRelatedToDrinking() + ","
                + d.getNeedExercise() + ","
                + d.getIsInfectious() + ","
                + d.getIsChronic();
    }

    private static String csv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
