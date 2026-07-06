package cn.edu.neusoft.cs.dap.preprocessing.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 本地疾病 SQLite 读取器，从 output/local_disease.db 读取 LocalDisease 数据。
 */
public class LocalSqliteDiseaseReader implements LocalDiseaseReader {

    private static final String SELECT_SQL = """
            SELECT id, category_l1, category_l2, disease_name, disease_slug,
                   description, cause, prevention, symptom, cure_dept, cure_way,
                   cure_duration, cured_prob, cost, checks, drugs, complication,
                   yibao, incidence, transmission,
                   possible_death, related_smoking, related_drinking,
                   need_exercise, is_infectious, is_chronic
            FROM local_disease
            """;

    private final File dbFile;

    public LocalSqliteDiseaseReader() {
        this.dbFile = GlobalParameters.resolveOutputFile("local_disease.db");
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC 驱动未找到", e);
        }
    }

    public LocalSqliteDiseaseReader(String fileName) {
        this.dbFile = GlobalParameters.resolveOutputFile(fileName);
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC 驱动未找到", e);
        }
    }

    @Override
    public List<LocalDisease> read(HashMap<String, Object> params) {
        List<LocalDisease> list = new ArrayList<>();
        if (!dbFile.exists()) {
            return list;
        }
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(SELECT_SQL)) {
            while (rs.next()) {
                LocalDisease d = new LocalDisease();
                d.setId(rs.getString("id"));
                d.setCategoryLevel1Name(rs.getString("category_l1"));
                d.setCategoryLevel2Name(rs.getString("category_l2"));
                d.setDiseaseName(rs.getString("disease_name"));
                d.setDiseaseSlug(rs.getString("disease_slug"));
                d.setDesc(rs.getString("description"));
                d.setCause(rs.getString("cause"));
                d.setPrevent(rs.getString("prevention"));
                d.setSymptom(rs.getString("symptom"));
                d.setCureDepartment(rs.getString("cure_dept"));
                d.setCureWay(rs.getString("cure_way"));
                d.setCureLasttime(rs.getString("cure_duration"));
                d.setCuredProb(rs.getString("cured_prob"));
                d.setCostMoney(rs.getString("cost"));
                d.setCheck(rs.getString("checks"));
                d.setRecommandDrug(rs.getString("drugs"));
                d.setAcompany(rs.getString("complication"));
                d.setYibaoStatus(rs.getString("yibao"));
                d.setGetProb(rs.getString("incidence"));
                d.setGetWay(rs.getString("transmission"));
                d.setPossibleDeath(rs.getInt("possible_death"));
                d.setRelatedToSmoking(rs.getInt("related_smoking"));
                d.setRelatedToDrinking(rs.getInt("related_drinking"));
                d.setNeedExercise(rs.getInt("need_exercise"));
                d.setIsInfectious(rs.getInt("is_infectious"));
                d.setIsChronic(rs.getInt("is_chronic"));
                list.add(d);
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQLite 读取失败: " + dbFile, e);
        }
        return list;
    }
}
