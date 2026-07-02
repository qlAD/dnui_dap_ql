package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquistion.local.DiseaseLocal;
import cn.edu.neusoft.cs.dap.common.GlobalParameters;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * DiseaseLocal CSV 写入器。
 */
public class CSVDiseaseLocalWriter implements DiseaseLocalWriter {

    private final String fileName;

    public CSVDiseaseLocalWriter(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void write(List<DiseaseLocal> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        try {
            writeCsv(file, list);
        } catch (IOException e) {
            throw new RuntimeException("CSV 写入失败: " + file.getAbsolutePath(), e);
        }
    }

    private void writeCsv(File file, List<DiseaseLocal> list) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write('﻿');
            for (DiseaseLocal d : list) {
                writer.write(toCsvLine(d));
                writer.newLine();
            }
        }
    }

    private String toCsvLine(DiseaseLocal d) {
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
