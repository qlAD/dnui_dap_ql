package cn.edu.neusoft.cs.homework.day07;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.util.List;

public class NeuCSVDeptWriter {

    public static void write(List<NeuDept> deptList, String filePath, boolean append) {
        if (deptList == null || deptList.isEmpty()) {
            return;
        }

        File file = new File(filePath);
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, append))) {
            if (!append) {
                bw.write("部门名称,部门简介,详情链接");
                bw.newLine();
            }

            for (NeuDept dept : deptList) {
                StringBuilder sb = new StringBuilder();
                sb.append(replaceComma(dept.getDeptName())).append(",");
                sb.append(replaceComma(dept.getDeptIntro())).append(",");
                sb.append(dept.getDeptLink());

                bw.write(sb.toString());
                bw.newLine();
            }
            System.out.println("CSV写入完成，共" + deptList.size() + "条部门数据");
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("写入CSV失败", e);
        }
    }

    private static String replaceComma(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(",", "，");
    }
}