package cn.edu.neusoft.cs.dap.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Web 页面路由控制器。
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/haodf")
    public String haodf() {
        return "haodf";
    }

    @GetMapping("/local")
    public String local() {
        return "local";
    }
}
