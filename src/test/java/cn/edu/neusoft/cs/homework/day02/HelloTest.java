package cn.edu.neusoft.cs.homework.day02;

/**
 * 测试类
 */
public class HelloTest {
    private static String java = "hello world";

    /**
     * 普通实例方法
     */
    public void test() {
        System.out.println("实例方法");
    }

    /**
     * 触发空指针异常方法
     */
    public static void nullPointerException(){
        HelloTest hellotest = null;
//        hellotest.test();
    }
    /**
     * 捕获异常的方法
     */
    public static void catchException() {
        try {
            int a = 1;
            int b = 0;
            int c = a / b;
            System.out.println(c);
        } catch (Exception e) {
            int a = 1;
            int b = 1;
            int c = a / b;
            System.out.println(c);
        } finally {
            System.out.println("一定会执行的代码");
        }
    }

    /**
     * testEqual 方法
     */
    public static void testEqual() {
        Long num1 = 178L;
        Long num2 = 178L;
        System.out.println(num1 == num2);

        Long num3 = 120L;
        Long num4 = 120L;
        System.out.println(num3 == num4);
    }

    /**
     * 主方法
     */
    public static void main(String[] args) {
        int a = 1;
        String b = "hello world";

        String say = "hello";
        int flag = 0;
        if (flag == 0) {
            System.out.println(say);
        }
        if (flag == 1) {
            System.out.println("world");
        } else {
            System.out.println("ok");
        }

        testEqual();
        catchException();
        nullPointerException();
    }
}
