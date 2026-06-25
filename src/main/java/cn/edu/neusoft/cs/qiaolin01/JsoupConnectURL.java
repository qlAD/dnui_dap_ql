package cn.edu.neusoft.cs.qiaolin01;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Jsoup 爬取学院信息
 */
public class JsoupConnectURL {
    private static final Logger logger = LoggerFactory.getLogger(JsoupConnectURL.class);

    public static void main(String[] args) {
        // 目标地址
        String urlSpec = "https://www.neusoft.edu.cn/html/820/";
        BufferedReader reader = null;
        HttpURLConnection conn = null;
        InputStream in = null;

        try {
            // 1. 创建 URL 对象
            URL url = new URL(urlSpec);
            // 2. 打开 http 连接
            conn = (HttpURLConnection) url.openConnection();

            // 3. 读取页面 HTML
            in = conn.getInputStream();
            reader = new BufferedReader(new InputStreamReader(in));

            String line;
            StringBuilder htmlSb = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                htmlSb.append(line);
            }
            String html = htmlSb.toString();

            // 4. Jsoup 解析 DOM
            Document doc = Jsoup.parse(html);

            // <div class="card">
            //     <a class="btn blue btn-square right" href="http://cs.neusoft.edu.cn/" target="_blank"><i class="iconfont icon-open"></i>访问网站</a>
            //     <div class="content">
            //         <h3>人工智能学院</h3>
            //         <p>人工智能学院设有计算机科学与技术、网络工程、物联网工程、人工智能、网络空间安全五个本科专业，对接国家对新一代信息技术人才的需求，具有鲜明的新工科特色...</p>
            //     </div>
            // </div>

            // 提取学院卡片数据
            Elements cards = doc.select(".card");
            logger.info("共爬取到 {} 个学院", cards.size());

            for (Element card : cards) {
                String name = card.select(".content h3").text();
                String introduction = card.select(".content p").text();
                String homeUrl = card.select("a.btn").attr("href");

                logger.info("【学院名称】:{}", name);
                logger.info("【学院简介】:{}", introduction);
                logger.info("【学院主页】:{}", homeUrl);
                logger.info("----------------------------------------");
            }
        } catch (Exception e) {
            logger.error("爬取失败，请检查网络或页面结构是否变化", e);
        } finally {
            // 关闭所有流、连接，释放资源
            try {
                if (reader != null) reader.close();
                if (in != null) in.close();
                if (conn != null) conn.disconnect();
            } catch (Exception e) {
                logger.error("流关闭异常", e);
            }
        }
    }
}