package cn.edu.neusoft.cs.dap.storage.local;

import cn.edu.neusoft.cs.dap.acquisition.local.LocalDisease;
import cn.edu.neusoft.cs.common.GlobalParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.sql.*;
import java.util.List;

/**
 * LocalDisease SQLite 写入器。
 */
public class LocalSqliteDiseaseWriter implements LocalDiseaseWriter {

    private static final Logger log = LoggerFactory.getLogger(LocalSqliteDiseaseWriter.class);

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS local_disease (
                id            TEXT PRIMARY KEY,
                category_l1   TEXT,
                category_l2   TEXT,
                disease_name  TEXT,
                disease_slug  TEXT,
                description   TEXT,
                cause         TEXT,
                prevention    TEXT,
                symptom       TEXT,
                cure_dept     TEXT,
                cure_way      TEXT,
                cure_duration TEXT,
                cured_prob    TEXT,
                cost          TEXT,
                checks        TEXT,
                drugs         TEXT,
                complication  TEXT,
                yibao         TEXT,
                incidence     TEXT,
                transmission  TEXT,
                possible_death     INTEGER DEFAULT 0,
                related_smoking    INTEGER DEFAULT 0,
                related_drinking   INTEGER DEFAULT 0,
                need_exercise      INTEGER DEFAULT 0,
                is_infectious      INTEGER DEFAULT 0,
                is_chronic         INTEGER DEFAULT 0
            )
            """;

    private static final String INSERT_SQL = """
            INSERT OR REPLACE INTO local_disease
            (id, category_l1, category_l2, disease_name, disease_slug,
             description, cause, prevention, symptom, cure_dept, cure_way,
             cure_duration, cured_prob, cost, checks, drugs, complication,
             yibao, incidence, transmission,
             possible_death, related_smoking, related_drinking,
             need_exercise, is_infectious, is_chronic)
            VALUES (?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?, ?,?,?,?,?,?)
            """;

    private final File dbFile;

    public LocalSqliteDiseaseWriter() {
        this.dbFile = GlobalParameters.resolveOutputFile("local_disease.db");
    }

    @Override
    public void write(List<LocalDisease> list) {
        log.info("开始写入 SQLite: {}，{} 条记录", dbFile, list.size());
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath())) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(CREATE_TABLE_SQL);
            }

            try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
                conn.setAutoCommit(false);
                for (LocalDisease d : list) {
                    setString(ps, 1, d.getId());
                    setString(ps, 2, d.getCategoryLevel1Name());
                    setString(ps, 3, d.getCategoryLevel2Name());
                    setString(ps, 4, d.getDiseaseName());
                    setString(ps, 5, d.getDiseaseSlug());
                    setString(ps, 6, d.getDesc());
                    setString(ps, 7, d.getCause());
                    setString(ps, 8, d.getPrevent());
                    setString(ps, 9, d.getSymptom());
                    setString(ps, 10, d.getCureDepartment());
                    setString(ps, 11, d.getCureWay());
                    setString(ps, 12, d.getCureLasttime());
                    setString(ps, 13, d.getCuredProb());
                    setString(ps, 14, d.getCostMoney());
                    setString(ps, 15, d.getCheck());
                    setString(ps, 16, d.getRecommandDrug());
                    setString(ps, 17, d.getAcompany());
                    setString(ps, 18, d.getYibaoStatus());
                    setString(ps, 19, d.getGetProb());
                    setString(ps, 20, d.getGetWay());
                    ps.setInt(21, d.getPossibleDeath());
                    ps.setInt(22, d.getRelatedToSmoking());
                    ps.setInt(23, d.getRelatedToDrinking());
                    ps.setInt(24, d.getNeedExercise());
                    ps.setInt(25, d.getIsInfectious());
                    ps.setInt(26, d.getIsChronic());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            }
            log.info("SQLite 写入完成: {}", dbFile);
        } catch (SQLException e) {
            throw new RuntimeException("SQLite 写入失败: " + dbFile, e);
        }
    }

    @Override
    public void update(String slug, LocalDisease d) {
        String sql = """
                UPDATE local_disease SET
                    category_l1=?, category_l2=?, disease_name=?, disease_slug=?,
                    description=?, cause=?, prevention=?, symptom=?, cure_dept=?, cure_way=?,
                    cure_duration=?, cured_prob=?, cost=?, checks=?, drugs=?, complication=?,
                    yibao=?, incidence=?, transmission=?,
                    possible_death=?, related_smoking=?, related_drinking=?,
                    need_exercise=?, is_infectious=?, is_chronic=?
                WHERE disease_slug=?
                """;
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setFields(ps, d);
            ps.setString(26, slug);
            int rows = ps.executeUpdate();
            log.info("SQLite 更新: slug={}, rows={}", slug, rows);
        } catch (SQLException e) {
            throw new RuntimeException("SQLite 更新失败: slug=" + slug, e);
        }
    }

    private void setFields(PreparedStatement ps, LocalDisease d) throws SQLException {
        setString(ps, 1, d.getCategoryLevel1Name());
        setString(ps, 2, d.getCategoryLevel2Name());
        setString(ps, 3, d.getDiseaseName());
        setString(ps, 4, d.getDiseaseSlug());
        setString(ps, 5, d.getDesc());
        setString(ps, 6, d.getCause());
        setString(ps, 7, d.getPrevent());
        setString(ps, 8, d.getSymptom());
        setString(ps, 9, d.getCureDepartment());
        setString(ps, 10, d.getCureWay());
        setString(ps, 11, d.getCureLasttime());
        setString(ps, 12, d.getCuredProb());
        setString(ps, 13, d.getCostMoney());
        setString(ps, 14, d.getCheck());
        setString(ps, 15, d.getRecommandDrug());
        setString(ps, 16, d.getAcompany());
        setString(ps, 17, d.getYibaoStatus());
        setString(ps, 18, d.getGetProb());
        setString(ps, 19, d.getGetWay());
        ps.setInt(20, d.getPossibleDeath());
        ps.setInt(21, d.getRelatedToSmoking());
        ps.setInt(22, d.getRelatedToDrinking());
        ps.setInt(23, d.getNeedExercise());
        ps.setInt(24, d.getIsInfectious());
        ps.setInt(25, d.getIsChronic());
    }

    private static void setString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value != null) {
            ps.setString(index, value);
        } else {
            ps.setNull(index, Types.VARCHAR);
        }
    }
}
