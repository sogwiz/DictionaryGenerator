package com.ignaciosuay.writer;



import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.core.SimpleAnalyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.IndexWriterConfig.OpenMode;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.Version;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.jsoup.Jsoup;
import org.jsoup.examples.HtmlToPlainText;
import sun.jvm.hotspot.oops.DoubleField;
import sun.jvm.hotspot.oops.LongField;

import java.io.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.StringTokenizer;


/**
 * Created by suay on 5/13/14.
 */
public class LuceneIndexWriter {

    public static final String FIELD_ENGLISH_SHORT = "english_short";
    public static final String FIELD_ENGLISH = "english";
    public static final String FIELD_ENGLISH_WORD = "english_1word";

    String indexPath = "";

    String jsonFilePath = "";

    IndexWriter indexWriter = null;

    public LuceneIndexWriter(String indexPath, String jsonFilePath) {
        this.indexPath = indexPath;
        this.jsonFilePath = jsonFilePath;
    }

    public void createIndex(){
        JSONArray jsonObjects = parseJSONFile();
        openIndex();
        addDocuments(jsonObjects);
        finish();
    }

    /**
     * Parse a Json file. The file path should be included in the constructor
     */
    public JSONArray parseJSONFile(){

        //Get the JSON file, in this case is in ~/resources/test.json
        InputStream jsonFile =  getClass().getResourceAsStream(jsonFilePath);
        Reader readerJson = new InputStreamReader(jsonFile);

        //Parse the json file using simple-json library
        Object fileObjects= JSONValue.parse(readerJson);
        JSONArray arrayObjects=(JSONArray)fileObjects;

        for(int i = 0; i< arrayObjects.size(); i++){
            JSONObject jsonObject = (JSONObject)arrayObjects.get(i);
            String english = (String)jsonObject.get("english");
            jsonObject.put("definition_html", english);
            english = new HtmlToPlainText().getPlainText(Jsoup.parse(english));
            jsonObject.put("english",english);
            arrayObjects.set(i, jsonObject);
        }

        return arrayObjects;

    }

    public boolean openIndex(){
        try {
            Path path = new File(indexPath).toPath();
            Directory dir = FSDirectory.open(path);

            Analyzer analyzer = new SimpleAnalyzer();
            IndexWriterConfig iwc = new IndexWriterConfig(analyzer);

            //Always overwrite the directory
            iwc.setOpenMode(OpenMode.CREATE);
            indexWriter = new IndexWriter(dir, iwc);

            return true;
        } catch (Exception e) {
            System.err.println("Error opening the index. " + e.getMessage());

        }
        return false;

    }

    /**
     * Add documents to the index
     */
    public void addDocuments(JSONArray jsonObjects){
        for(JSONObject object : (List<JSONObject>) jsonObjects){
            Document doc = new Document();
            for(String field : (Set<String>) object.keySet()){
                try{
                    //sometimes the field is null
                Class type = object.get(field).getClass();
                if(type.equals(String.class)){
                    if(field.equalsIgnoreCase(FIELD_ENGLISH)) {
                        //place importance on the first X words
                        int leadinLength = 3;
                        String text = (String)object.get(field);
                        String textShort = "";
                        String[] tokens = text.split(" ");
                        if(tokens.length<leadinLength){
                            textShort= text;
                        }else {
                            for(int i =0; i<leadinLength; i++){
                                if(i==0){
                                    if(tokens[i].equalsIgnoreCase("to") || tokens[i].equalsIgnoreCase("a")|| tokens[i].equalsIgnoreCase("an")){

                                    }else {
                                        textShort += tokens[i] + " ";
                                    }
                                }else {
                                    textShort += tokens[i] + " ";
                                }

                            }
                        }

                        textShort = pruneBeginningOfString(textShort);
                        String word = textShort.split(" ")[0];

                        TextField myFieldLeadin = new TextField(FIELD_ENGLISH_SHORT,textShort, Field.Store.YES);
                        myFieldLeadin.setBoost(10);
                        doc.add(myFieldLeadin);

                        FieldType myStringType = new FieldType(StringField.TYPE_STORED);
                        myStringType.setOmitNorms(false);
                        Field myFieldWordString = new Field(FIELD_ENGLISH_WORD,word, myStringType);
                        myFieldWordString.setBoost(50);
                        //Start with a copy of the standard field type
                        doc.add(myFieldWordString);

                        String english = (String) object.get(field);
                        english = english.substring(0, Math.min(english.length(), 100));
                        doc.add(new TextField(field, english, Field.Store.YES));
                    }else {
                        doc.add(new StringField(field, (String) object.get(field), Field.Store.YES));
                    }

                }else if(type.equals(Long.class)){
                    doc.add(new LegacyLongField(field, (long)object.get(field), Field.Store.YES));
                }else if(type.equals(Double.class)){
                    doc.add(new LegacyDoubleField(field, (double)object.get(field), Field.Store.YES));
                }else if(type.equals(Boolean.class)){
                    doc.add(new StringField(field, object.get(field).toString(), Field.Store.YES));
                }else if(type.equals(JSONArray.class)){
                    doc.add(new TextField(field, object.get(field).toString(), Field.Store.YES));
                }
            }catch(Exception e){
                e.printStackTrace();
                    System.out.println("error with object " + object);
                }
            }
            try {
                indexWriter.addDocument(doc);
            } catch (IOException ex) {
                System.err.println("Error adding documents to the index. " +  ex.getMessage());
            }
        }
    }

    public String pruneBeginningOfString(String original){
        String prunedString = original.replace("1) ","");
                //.replace("a ", "").replace("an ", "").replace("the ", "");
        return prunedString;
    }

    /**
     * Write the document to the index and close it
     */
    public void finish(){
        try {
            indexWriter.commit();
            indexWriter.close();
        } catch (IOException ex) {
            System.err.println("We had a problem closing the index: " + ex.getMessage());
        }
    }


}