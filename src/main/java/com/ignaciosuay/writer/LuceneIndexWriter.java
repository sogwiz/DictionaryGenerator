package com.ignaciosuay.writer;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.core.SimpleAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.FieldType;
import org.apache.lucene.document.LegacyDoubleField;
import org.apache.lucene.document.LegacyLongField;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.IndexWriterConfig.OpenMode;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.jsoup.Jsoup;
import org.jsoup.examples.HtmlToPlainText;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by suay on 5/13/14.
 */
public class LuceneIndexWriter {

    Logger logger = LoggerFactory.getLogger(LuceneIndexWriter.class);

    public static final String FIELD_ENGLISH_SHORT = "english_short";
    public static final String FIELD_ENGLISH = "english";
    public static final String FIELD_ENGLISH_WORD = "english_1word";

    String indexPath = "";

    String jsonFilePath = "";

    IndexWriter indexWriter = null;

    public LuceneIndexWriter(String indexPath, String jsonFilePath) {
        this.indexPath = indexPath;
        this.jsonFilePath = jsonFilePath;
        logger.info("Index Path = " + indexPath);
        logger.info("JSON Input = " + jsonFilePath);
    }

    public void createIndex(String newEntriesFile) throws Exception{
        logger.info("In create index");
        JSONArray jsonObjects = parseJSONFile(this.jsonFilePath, newEntriesFile);
        openIndex();
        addDocuments(jsonObjects);
        finish();
    }
    public void createIndex() throws Exception{
        createIndex(null);
    }

    /**
     * Parse a Json definitions file. The file path should be included in the constructor
     */
    public JSONArray parseJSONFile(String jsonFilePath, String newEntriesFile) throws Exception{

        //Get the JSON file, in this case is in ~/resources/test.json
        FileInputStream fileInputStream = new FileInputStream(new File(jsonFilePath));
        //InputStream jsonFile =  getClass().getResourceAsStream(jsonFilePath);
        Reader readerJson = new InputStreamReader(fileInputStream);

        //Parse the json file using simple-json library
        Object fileObjects= JSONValue.parse(readerJson);
        JSONArray arrayObjects=(JSONArray)fileObjects;

        List<JSONObject> objects =
            (List<JSONObject>) arrayObjects.stream().map(e -> (JSONObject)e).collect(Collectors.toList());

        FileReaderCSV fileReaderCSV = new FileReaderCSV();
        List<JSONObject> filtered = objects;

        //if there is a filter file for new entries, then honor the filter
        //else don't worry about filtering
        logger.info("\nShould honor filter for new entries file " + newEntriesFile + " = " + String.valueOf(newEntriesFile == null));
        if(newEntriesFile!=null){
            Set<Long> newEntries = fileReaderCSV.getNewEntries(
                newEntriesFile);
            filtered = objects.stream().filter(e -> newEntries.contains(e.get("searchkeynum")))
                .collect(Collectors.toList());
        }

        JSONArray jsonArray = new JSONArray();
        for(int i = 0; i< filtered.size(); i++){
            JSONObject jsonObject = (JSONObject)filtered.get(i);
            String english = jsonObject.get("english").toString();
            jsonObject.put("definition_html", english);
            english = new HtmlToPlainText().getPlainText(Jsoup.parse(english));
            jsonObject.put("english",english);
            jsonArray.add(jsonObject);
        }
        return jsonArray;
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
            logger.error("Error opening the index. " + e.getMessage());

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
                            text = pruneBeginningOfString(text);

                            String textShort = "";
                            String[] tokens = text.split(" ");
                            if(tokens.length<leadinLength){
                                textShort= text;
                            }else {
                                for(int i =0; i<leadinLength; i++){
                                    if(i==0){
                                        //don't count certain words like "to", "a", "an"
                                        if(tokens[i].equalsIgnoreCase("to") || tokens[i].equalsIgnoreCase("a")|| tokens[i].equalsIgnoreCase("an")){

                                        }else {
                                            textShort += tokens[i] + " ";
                                        }
                                    }else {
                                        textShort += tokens[i] + " ";
                                    }
                                }
                            }

                            //textShort = pruneBeginningOfString(textShort);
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
                            doc.add(new StoredField("english_orig", (String) object.get(field)));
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
                    System.out.println("error with object " + object);
                    e.printStackTrace();
                    logger.error("error with object " + object +"\n" + e.getStackTrace());
                }
            }
            try {
                indexWriter.addDocument(doc);
            } catch (IOException ex) {
                System.err.println("Error adding documents to the index. " +  ex.getMessage());
                logger.error("Error adding documents to the index. " +  ex.getMessage());
            }
        }
    }

    public String pruneBeginningOfString(String original){
        String prunedString = original.replace("1) ","");
        prunedString = prunedString.replaceFirst("\\[ctx\\].*/ctx\\]","").replaceAll("\\[ctx\\]","").replaceAll("\\[","").replaceAll("]","").replaceFirst(":","").replaceFirst(";","").replaceFirst("\"","");
        prunedString = prunedString.trim();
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
            logger.error("We had a problem closing the index: " + ex.getMessage());
        }
    }


}