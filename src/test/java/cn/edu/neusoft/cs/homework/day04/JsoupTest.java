package cn.edu.neusoft.cs.homework.day04;

import org.jsoup.Jsoup;
import org.jsoup.Connection;
import org.jsoup.nodes.Document;

import java.io.IOException;

public class JsoupTest {
    public static void main(String[] args) {
        Connection conn = Jsoup.connect("https://www.neusoft.edu.cn");
        try {
            Document doc = conn.get();
            System.out.println(doc.html());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
