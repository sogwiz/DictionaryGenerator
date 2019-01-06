package com.ignaciosuay.writer;

import java.lang.reflect.Method;

import org.slf4j.MDC;
import org.testng.annotations.AfterTest;
import org.testng.annotations.BeforeTest;

public class MainAppTest {

/*
    public static String MDC_TEST_NAME = "testname";

    @BeforeTest(alwaysRun=true, enabled = true)
    public void setup(Method testMethod) throws Exception {
        try{
            //TODO: what??
        } finally {
            System.out.println("in setup");
            beginTestLogging(this.getClass().getName()+"."+testMethod.getName());
        }
    }

    public void beginTestLogging(String testName) throws Exception {
        System.out.println("beginTestLogging");
        MDC.put(MDC_TEST_NAME, testName);
    }

    @AfterTest(alwaysRun = true)
    public void testCleanUp() throws Exception {
        try {
            //TODO: clean up
        } finally {
            stopTestLogging();
        }
    }

    public void stopTestLogging() {
        System.out.println("test name is " + MDC.get(MDC_TEST_NAME));
        String name = MDC.get(MDC_TEST_NAME);
        MDC.remove(MDC.get(MDC_TEST_NAME));
    }

*/
}
