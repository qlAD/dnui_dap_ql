package cn.edu.neusoft.cs.dap.common;

import java.io.File;

/**
 * 全局参数，统一管理输出路径等配置。
 */
public final class GlobalParameters {

    private GlobalParameters() {
    }

    private static String outputDir;

    public static String getOutputDir() {
        if (outputDir == null) {
            outputDir = System.getProperty("dap.output.dir", "./output");
        }
        return outputDir;
    }

    public static File resolveOutputFile(String fileName) {
        File dir = new File(getOutputDir());
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, fileName).getAbsoluteFile().toPath().normalize().toFile();
    }
}
