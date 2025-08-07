package com.ignaciosuay.writer;
import org.apache.lucene.document.Document;
import org.testng.Assert;
import java.lang.reflect.Method;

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

    @Test
    void testStandardTextBoost() throws Exception {
        LuceneIndexWriter writer = new LuceneIndexWriter(null, null);
        Document doc = new Document();
        String testText = "The quick brown fox jumps over the lazy dog.";

        // Use reflection to access the private method
        Method method = LuceneIndexWriter.class.getDeclaredMethod("addEnglishFieldsToDocument", Document.class, String.class);
        method.setAccessible(true);
        method.invoke(writer, doc, testText);

        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD));
        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT));
        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH));

        // Check boosts
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD).boost(), 50.0f);
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT).boost(), 10.0f);

        // Check field values
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD).stringValue().trim(), "quick");
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT).stringValue().trim(), "quick brown fox");
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH).stringValue(), testText.substring(0, Math.min(testText.length(), 100)));
    }

    @Test
    void testStandard1TextBoost() throws Exception {
        LuceneIndexWriter writer = new LuceneIndexWriter(null, null);
        Document doc = new Document();
        String testText = "The Sargon the great";

        // Use reflection to access the private method
        Method method = LuceneIndexWriter.class.getDeclaredMethod("addEnglishFieldsToDocument", Document.class, String.class);
        method.setAccessible(true);
        method.invoke(writer, doc, testText);

        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD));
        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT));
        Assert.assertNotNull(doc.getField(LuceneIndexWriter.FIELD_ENGLISH));

        // Check boosts
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD).boost(), 50.0f);
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT).boost(), 10.0f);

        // Check field values
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_WORD).stringValue().trim(), "Sargon");
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH_SHORT).stringValue().trim(), "Sargon the great");
        Assert.assertEquals(doc.getField(LuceneIndexWriter.FIELD_ENGLISH).stringValue(), testText.substring(0, Math.min(testText.length(), 100)));
    }
}
