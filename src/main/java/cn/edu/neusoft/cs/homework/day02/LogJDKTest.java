package cn.edu.neusoft.cs.homework.day02;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JDK 原生日志测试类
 */
public class LogJDKTest {
    private static Logger log = Logger.getLogger(LogJDKTest.class.toString());

    /**
     * 主方法
     *
     * @param args 命令行传入参数数组
     */
    public static void main(String[] args) {
        log.setLevel(Level.INFO);
        log.finest("finest");
        log.finer("finer");
        log.fine("fine");
        log.config("config");
        log.info("info");
        log.warning("warning");
        log.severe("server");
    }
}