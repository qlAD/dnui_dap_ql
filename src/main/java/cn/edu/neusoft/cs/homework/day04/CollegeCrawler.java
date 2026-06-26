package cn.edu.neusoft.cs.homework.day04;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CollegeCrawler {

    private static final Logger logger = LoggerFactory.getLogger(CollegeCrawler.class);

    public static void main(String[] args) {
        Connection conn = Jsoup.connect("https://www.neusoft.edu.cn/html/820/");

        //  <div class="card">
        //      <a class="btn blue btn-square right" href="http://cs.neusoft.edu.cn/" target="_blank"><i class="iconfont icon-open"></i>访问网站</a>
        //      <div class="content">
        //          <h3>人工智能学院</h3>
        //          <p>人工智能学院设有计算机科学与技术、网络工程、物联网工程、人工智能、网络空间安全五个本科专业，对接国家对新一代信息技术人才的需求，具有鲜明的新工科特色...</p>
        //      </div>
        //  </div>

        try {
            Document doc = conn.get();

            Elements cards = doc.select(".card");

            for (Element card : cards) {
                String name = card.select(".content h3").text();
                String introduction = card.select(".content p").text();
                String homeUrl = card.select("a.btn").attr("href");

                logger.info("学院名称:" + name);
                logger.info("学院简介:" + introduction);
                logger.info("学院主页地址:" + homeUrl);
                logger.info("----------------------------------------");
            }
        } catch (Exception e) {
            logger.error("爬取失败，请检查网络或页面结构是否变化", e);
        }
    }
}