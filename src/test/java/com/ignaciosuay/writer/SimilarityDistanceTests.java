package com.ignaciosuay.writer;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import info.debatty.java.stringsimilarity.JaroWinkler;
import info.debatty.java.stringsimilarity.NormalizedLevenshtein;

/**
 * Created by sargonbenjamin on 12/8/17.
 */
public class SimilarityDistanceTests {



    @Test(dataProvider = "simdist")
    public void testJaroWinkler(String first, String second){
        System.out.println(first + " , " + second + " : " + new JaroWinkler().similarity(first, second));
    }


    @Test(dataProvider = "simdist")
    public void testLevenshstein(String first, String second){
        System.out.println(first + " , " + second + " : " + new NormalizedLevenshtein().distance(first, second));
    }

    @DataProvider(name = "simdist")
    public static Object[][] searchTerms() {
        return new Object[][] {{"samaritan", "samaria"}, {"samaria", "samaritan"}, {"man", "mon"},{"mon", "man"}, {"woman", "oman"},{"woman", "womn"},
            {"tea", "tear"}, {"tear", "tea"}, {"banana", "bananas"},{"bananas", "banana"},
            {"beta", "better"}, {"into", "intro"}, {"incognito", "incogn"},{"manifesto", "manifest"},{"water", "wait"},{"book", "books"},
            {"book", "booking"}, {"baby", "babies"}};
    }
}
