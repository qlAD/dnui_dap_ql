package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病 CSV 读取器，从 output/local_disease.csv 读取 LocalDisease 数据。
 */
public class LocalCSVDiseaseReader implements LocalDiseaseReader {

    private final Path filePath;

    public LocalCSVDiseaseReader() {
        this.filePath = GlobalParameters.resolveOutputFile("local_disease.csv").toPath();
    }

    public LocalCSVDiseaseReader(String fileName) {
        this.filePath = GlobalParameters.resolveOutputFile(fileName).toPath();
    }

    @Override
    public List<LocalDisease> read(HashMap<String, Object> params) {
        List<LocalDisease> list = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return list;
        }
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            // 跳过 BOM
            reader.mark(1);
            int first = reader.read();
            if (first != 0xFEFF) {
                reader.reset();
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] fields = parseCsvLine(line);
                if (fields.length < 26) continue;

                LocalDisease d = new LocalDisease();
                d.setId(fields[0]);
                d.setCategoryLevel1Name(fields[1]);
                d.setCategoryLevel2Name(fields[2]);
                d.setDiseaseName(fields[3]);
                d.setDiseaseSlug(fields[4]);
                d.setDesc(fields[5]);
                d.setCause(fields[6]);
                d.setPrevent(fields[7]);
                d.setSymptom(fields[8]);
                d.setCureDepartment(fields[9]);
                d.setCureWay(fields[10]);
                d.setCureLasttime(fields[11]);
                d.setCuredProb(fields[12]);
                d.setCostMoney(fields[13]);
                d.setCheck(fields[14]);
                d.setRecommandDrug(fields[15]);
                d.setAcompany(fields[16]);
                d.setYibaoStatus(fields[17]);
                d.setGetProb(fields[18]);
                d.setGetWay(fields[19]);
                d.setPossibleDeath(parseInt(fields[20]));
                d.setRelatedToSmoking(parseInt(fields[21]));
                d.setRelatedToDrinking(parseInt(fields[22]));
                d.setNeedExercise(parseInt(fields[23]));
                d.setIsInfectious(parseInt(fields[24]));
                d.setIsChronic(parseInt(fields[25]));
                list.add(d);
            }
        } catch (IOException e) {
            throw new RuntimeException("CSV 读取失败: " + filePath, e);
        }
        return list;
    }

    /**
     * 解析一行 CSV，正确处理引号内的逗号和转义引号。
     */
    private static String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(sb.toString());
                    sb.setLength(0);
                } else {
                    sb.append(c);
                }
            }
        }
        fields.add(sb.toString());
        return fields.toArray(new String[0]);
    }

    private static int parseInt(String s) {
        if (s == null || s.isEmpty()) return 0;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
