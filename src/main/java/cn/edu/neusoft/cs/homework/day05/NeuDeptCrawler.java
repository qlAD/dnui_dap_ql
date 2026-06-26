package cn.edu.neusoft.cs.homework.day05;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class NeuDeptCrawler {
    public static void main(String[] args) {
        Connection conn = Jsoup.connect("https://www.neusoft.edu.cn/html/955/");

        try {
            Document doc = conn.get();
            Elements deptDivs = doc.getElementsByClass("card");

            for (Element deptDiv : deptDivs) {
                String deptName = getFirstElementText(deptDiv, "h3");
                System.out.println("【部门】" + deptName);

                String deptIntro = getFirstElementText(deptDiv, "p");
                System.out.println("【简介】" + deptIntro);

                String deptLink = deptDiv.getElementsByTag("a").get(0).absUrl("href");
                System.out.println("【链接】"  + deptLink);

                System.out.println();

            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String getFirstElementText(Element element, String tagName) {
        Elements elements = element.getElementsByTag(tagName);
        return elements.get(0).text();
    }
}
