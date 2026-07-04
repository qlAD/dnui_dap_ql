package cn.edu.neusoft.cs.homework.day07;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class NeuDeptCrawler {
    private static final String CSV_PATH = "./dept_info.csv";

    public static void main(String[] args) {
        Connection conn = Jsoup.connect("https://www.neusoft.edu.cn/html/955/");
        List<NeuDept> deptList = new ArrayList<>();

        try {
            Document doc = conn.get();
            Elements deptDivs = doc.getElementsByClass("card");

            for (Element deptDiv : deptDivs) {
                String deptName = getFirstElementText(deptDiv, "h3");
                System.out.println("【部门】" + deptName);

                String deptIntro = getFirstElementText(deptDiv, "p");
                System.out.println("【简介】" + deptIntro);

                String deptLink = deptDiv.getElementsByTag("a").get(0).absUrl("href");
                System.out.println("【链接】" + deptLink);

                System.out.println();

                NeuDept dept = new NeuDept();
                dept.setDeptName(deptName);
                dept.setDeptIntro(deptIntro);
                dept.setDeptLink(deptLink);
                deptList.add(dept);
            }
            NeuCSVDeptWriter.write(deptList, CSV_PATH, false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String getFirstElementText(Element element, String tagName) {
        Elements elements = element.getElementsByTag(tagName);
        return elements.get(0).text();
    }
}
