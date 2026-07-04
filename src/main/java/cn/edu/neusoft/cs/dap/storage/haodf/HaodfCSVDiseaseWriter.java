package cn.edu.neusoft.cs.dap.storage.haodf;

import cn.edu.neusoft.cs.dap.acquisition.haodf.HaodfDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * CSV 疾病数据写入器。
 */
public class HaodfCSVDiseaseWriter implements HaodfDiseaseWriter {

    private final String fileName;

    public HaodfCSVDiseaseWriter(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void write(List<HaodfDisease> list) {
        File file = GlobalParameters.resolveOutputFile(fileName);
        try {
            writeCsv(file, list);
        } catch (IOException e) {
            throw new RuntimeException("CSV 写入失败: " + file.getAbsolutePath(), e);
        }
    }

    private void writeCsv(File file, List<HaodfDisease> list) throws IOException {
        try (BufferedWriter bw = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            for (HaodfDisease d : list) {
                bw.write(toCsvLine(d));
                bw.newLine();
            }
        }
    }

    private static String toCsvLine(HaodfDisease d) {
        return escape(d.getDiseaseName()) + ","
                + escape(d.getCategoryLevel1Name()) + ","
                + escape(d.getCategoryLevel2Name()) + ","
                + escape(d.getCategoryLevel3Name()) + ","
                + escape(d.getDiseaseUrl()) + ","
                + escape(d.getIntroduction()) + ","
                + escape(d.getEtiology()) + ","
                + escape(d.getSymptoms()) + ","
                + escape(d.getPreventiveMeasures()) + ","
                + escape(d.getDiagnosticTests()) + ","
                + escape(d.getTreatmentMethods()) + ","
                + escape(d.getNutritionAndDiet()) + ","
                + escape(d.getPrecautions()) + ","
                + escape(d.getRehabilitationExercises()) + ","
                + escape(d.getPrognosis()) + ","
                + escape(d.getResearchAndAdvancements()) + ","
                + d.getPossibleDeath() + ","
                + d.getRelatedToSmoking() + ","
                + d.getRelatedToDrinking() + ","
                + d.getNeedExercise();
    }

    private static String escape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
