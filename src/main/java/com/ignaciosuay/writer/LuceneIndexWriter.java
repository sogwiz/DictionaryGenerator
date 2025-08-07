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
 * responsible for creating and managing the Lucene search index
 * 
 */
public class LuceneIndexWriter {

    Logger logger = LoggerFactory.getLogger(LuceneIndexWriter.class);

    public static final String FIELD_ENGLISH_SHORT = "english_short";
    public static final String FIELD_ENGLISH = "english";
    public static final String FIELD_ENGLISH_WORD = "english_1word";

    private final String indexPath;
    private final String jsonFilePath;
    IndexWriter indexWriter = null;

    public LuceneIndexWriter(String indexPath, String jsonFilePath) {
        this.indexPath = indexPath;
        this.jsonFilePath = jsonFilePath;
        logger.info("Index Path = " + indexPath);
        logger.info("JSON Input = " + jsonFilePath);
    }

    /**
     * Create the index from the JSON file specified in the constructor
     * If newEntriesFile is not null, it will filter the entries to only include those that are in the newEntriesFile
     * @param newEntriesFile
     * @throws Exception
     */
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
     * Optionally filters the entries based on a CSV file of new entries.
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

        List<JSONObject> filtered = objects;

        //if there is a filter file for new entries, then honor the filter
        //else don't worry about filtering
        if(newEntriesFile!=null){
            logger.info("\nHonoring filter for new entries file: " + newEntriesFile);
            FileReaderCSV fileReaderCSV = new FileReaderCSV();
            Set<Long> newEntries = fileReaderCSV.getNewEntries(
                newEntriesFile);
            filtered = objects.stream().filter(e -> newEntries.contains(e.get("searchkeynum")))
                .collect(Collectors.toList());
        }else {
            logger.info("\nNo filter file for new entries provided.");
        }

        JSONArray jsonArray = new JSONArray();
        for(JSONObject jsonObject : filtered){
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
            return false;
        }
    }

    /**
     * Add documents to the index
     * Iterates through the JSON array and creates a Lucene Document for each entry. It adds each field from the JSONObject as a Lucene Field, specifying the type of field (e.g., TextField, StringField, LegacyLongField) to control how it's indexed and stored
     * BOOST:
     * english_1word (Boost 50): Highest relevance for exact, first-word matches.
     * english_short (Boost 10): High relevance for matches within the first few words.
     * english (Default Boost): Standard relevance for matches anywhere else in the definition.
     */
    public void addDocuments(JSONArray jsonObjects){
        for(JSONObject object : (List<JSONObject>) jsonObjects){
            Document doc = new Document();
            for(String field : (Set<String>) object.keySet()){
                try{
                    //sometimes the field is null
                    //Class type = object.get(field).getClass();
                    Object fieldValue = object.get(field);
                    //if(type.equals(String.class)){
                    if(fieldValue != null){
                        if(field.equalsIgnoreCase(FIELD_ENGLISH)) {
                            addEnglishFieldsToDocument(doc, (String) fieldValue);
                        }else {
                            addFieldToDocument(doc, field, fieldValue);
                        }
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

    /**
     * Adds the different versions of the "english" field to the Lucene Document with appropriate boosts.
     * This encapsulates the complex logic for boosting.
     *
     * @param doc The Lucene Document to add fields to.
     * @param english The original English text from the JSON object.
     */
    private void addEnglishFieldsToDocument(Document doc, String english) {
        // place importance on the first X words
        int leadinLength = 3;
        String text = english;
        text = pruneBeginningOfString(text);

        String textShort = "";
        String[] tokens = text.split(" ");
        if (tokens.length < leadinLength) {
            textShort = text;
        } else {
            int tokensToInclude = leadinLength;
            int startIndex = 0;
            String firstToken = tokens.length > 0 ? tokens[0].toLowerCase() : "";

            // Check if the first word is an unimportant word and adjust the start index
            if (tokens.length > 0 && (firstToken.equals("to") || firstToken.equals("a") || firstToken.equals("an")
                    || firstToken.equals("the"))) {
                startIndex = 1;
            }

            // Build the textShort string from the adjusted start index
            for (int i = startIndex; i < tokens.length && tokensToInclude > 0; i++) {
                textShort += tokens[i] + " ";
                tokensToInclude--;
            }
        }

        // textShort = pruneBeginningOfString(textShort);
        String word = textShort.split(" ")[0];

        // 1. Add the first word of the english definition as a StringField with a high
        // boost (Boost 50)
        FieldType myStringType = new FieldType(StringField.TYPE_STORED);
        myStringType.setOmitNorms(false);
        Field myFieldWordString = new Field(FIELD_ENGLISH_WORD, word, myStringType);
        myFieldWordString.setBoost(50);
        // Start with a copy of the standard field type
        doc.add(myFieldWordString);

        // 2. Add the lead-in words field as a TextField with a boost (Boost 10)
        TextField myFieldLeadin = new TextField(FIELD_ENGLISH_SHORT, textShort, Field.Store.YES);
        myFieldLeadin.setBoost(10);
        doc.add(myFieldLeadin);

        // 3. Add the full, but truncated, english field (Default Boost)
        String englishTruncated = english.substring(0, Math.min(english.length(), 100));
        doc.add(new TextField(FIELD_ENGLISH, englishTruncated, Field.Store.YES));
        doc.add(new StoredField("english_orig", english));
    }

    /**
     * Adds a generic field to the Lucene Document based on its type from the JSON object.
     * This centralizes the logic for type-specific field creation.
     *
     * @param doc The Lucene Document to add the field to.
     * @param fieldName The name of the field.
     * @param fieldValue The value of the field.
     */
    private void addFieldToDocument(Document doc, String fieldName, Object fieldValue) {
        Class<?> type = fieldValue.getClass();
        if (type.equals(String.class)) {
            doc.add(new StringField(fieldName, (String) fieldValue, Field.Store.YES));
        } else if (type.equals(Long.class)) {
            doc.add(new LegacyLongField(fieldName, (long) fieldValue, Field.Store.YES));
        } else if (type.equals(Double.class)) {
            doc.add(new LegacyDoubleField(fieldName, (double) fieldValue, Field.Store.YES));
        } else if (type.equals(Boolean.class)) {
            doc.add(new StringField(fieldName, fieldValue.toString(), Field.Store.YES));
        } else if (type.equals(JSONArray.class)) {
            doc.add(new TextField(fieldName, fieldValue.toString(), Field.Store.YES));
        }
    }

    /**
     * Removes common prefixes and special characters from the beginning of a string.
     * This helps create cleaner, more accurate lead-in text for boosting.
     *
     * @param original The original string to prune.
     * @return The pruned string.
     */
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