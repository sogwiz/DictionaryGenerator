package com.ignaciosuay.writer;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.FilenameFilter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.core.SimpleAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.MultiFieldQueryParser;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.jsoup.Jsoup;
import org.jsoup.examples.HtmlToPlainText;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.TestListenerAdapter;
import org.testng.TestNG;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import info.debatty.java.stringsimilarity.JaroWinkler;

/**
 * Created by suay on 5/13/14.
 * To run this entire test class as an application, the functions are named in alphabetical order because JUnit will run them alphabetically
 * The order in which the tests are run is important if this entire test class is run
 */
public class LuceneIndexWriterTest{

    Logger logger = LoggerFactory.getLogger(LuceneIndexWriterTest.class);

    static final int MAX_RESULTS = 30;
    static final String INDEX_PATH = System.getProperty("INDEX_PATH", "indexDir");
    //static final String JSON_FILE_PATH = System.getProperty("FILE_DEFINITIONS","/searchterms.json");
    //static final String JSON_FILE_PATH = "/output.json";
    static final String JSON_FILE_PATH = System.getProperty("FILE_INPUT","/Users/sargonbenjamin/dev/playground/scraper_assyrian/output.json");
    static final String termsFile = System.getProperty("FILE_TERMS","/dictionary_words20k.csv");
    static final String DIR_TARGET = "target";
    static final String DIR_WEST = System.getProperty("DIR_WEST","/Users/sogwiz/dev/playground/tutorial/tutorial/syriac20k");
    static final String DIR_OUTPUT = System.getProperty("DIR_OUTPUT","/tmp/dictionary");
    static final String FILE_NEW_ENTRIES = System.getProperty("FILE_ENTRIES", null);
    //static final String FILE_NEW_ENTRIES = System.getProperty("FILE_ENTRIES", "/Users/sargonbenjamin/dev/playground/DictionaryGenerator/src/test/resources/updaternewentries.csv");
    //static final String FILE_NEW_ENTRIES = System.getProperty("FILE_ENTRIES", "/updaternewentries.csv");

    static final String KEY_PART_OF_SPEECH = "partofspeech";
    static final String KEY_SEARCHKEY = "searchkey";
    static final String KEY_WEST = "west";
    static final String KEY_WEST_WESTERN = "west_western";
    static final String KEY_EAST = "east";
    static final String KEY_PHONETIC = "phonetic";
    static final String KEY_PHONETIC_WEST = "phonetic_west";
    static final String KEY_ENGLISH = "english";
    static final String KEY_AUDIO = "audio";
    static final String KEY_AUDIO_WEST = "audio_west";
    static final String KEY_TEXT = "text";
    static final String KEY_CONTEXT = "context";
    static final String KEY_DEFINITION_HTML = "definition_html";
    static final String KEY_DEFINITION_ARR = "definition_arr";
    static final String KEY_BOOST = "score";
    static final String KEY_ENGLISH_SHORT = "english_short";
    static final String KEY_CF = "cf";
    boolean shouldWriteToFile = false;

    static int searchKeyWest = 100000;

    ConcurrentMap<String, JSONArray> hashEast;
    ConcurrentMap<String, JSONArray> hashWest;

    public static void main(String[] args) {
        TestListenerAdapter tla = new TestListenerAdapter();
        TestNG testng = new TestNG();
        testng.setTestClasses(new Class[] { LuceneIndexWriterTest.class });
        testng.addListener(tla);
        testng.run();
    }

    @BeforeClass
    public void setup(){
        hashEast = new ConcurrentHashMap<String, JSONArray>();
        hashWest = new ConcurrentHashMap<String, JSONArray>();
        System.out.println("\nCONFIG:\nINDEX_PATH =" + INDEX_PATH );
        System.out.println("JSON_FILE_PATH = " + JSON_FILE_PATH);
        System.out.println("DIR_WEST = " + DIR_WEST);
    }

    @Test
    public void testCreateIndex(){
        try {
            LuceneIndexWriter lw = new LuceneIndexWriter(INDEX_PATH, JSON_FILE_PATH);
            lw.createIndex(FILE_NEW_ENTRIES);

            //Check the index has been created successfully
            Path path = new File(INDEX_PATH).toPath();
            logger.info("Path to index is " + path.getFileName() + " : " + path.toAbsolutePath() + " : " + path.toString());
            Directory indexDirectory = FSDirectory.open(path);
            IndexReader indexReader = DirectoryReader.open(indexDirectory);

            int numDocs = indexReader.numDocs();
            //assertEquals(numDocs, 3);

            for ( int i = 0; i < numDocs; i++)
            {
                Document document = indexReader.document( i);
                System.out.println( "d=" +document);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    public void testQuery() throws Exception{
        String term = "feminine";
        logger.info("Term is " + term);
        Path path = new File(INDEX_PATH).toPath();
        Directory indexDirectory = FSDirectory.open(path);
        IndexReader indexReader = DirectoryReader.open(indexDirectory);
        final IndexSearcher indexSearcher = new IndexSearcher(indexReader);

        Query q, queryWord;

        Analyzer analyzer = new SimpleAnalyzer();

        HashMap<String,Float> boosts = new HashMap<String,Float>();
        //boosts.put(LuceneIndexWriter.FIELD_ENGLISH_WORD, 30.0f);
        //boosts.put(LuceneIndexWriter.FIELD_ENGLISH_SHORT, 2.0f);
        MultiFieldQueryParser queryParser = new MultiFieldQueryParser(
            new String[] {LuceneIndexWriter.FIELD_ENGLISH_SHORT, LuceneIndexWriter.FIELD_ENGLISH},
            analyzer, boosts);
        q = queryParser.parse(term);

        BooleanQuery.Builder queryBuilder = new BooleanQuery.Builder();
        queryBuilder.add(new TermQuery(new Term(LuceneIndexWriter.FIELD_ENGLISH_WORD, term)), BooleanClause.Occur.SHOULD);
        queryBuilder.add(q, BooleanClause.Occur.SHOULD);

        TopDocs topDocs = indexSearcher.search(queryBuilder.build(), MAX_RESULTS);


        Term termInstance = new Term("english_short", term);
        long termFreq = indexReader.totalTermFreq(termInstance);
        long docCount = indexReader.docFreq(termInstance);
        //System.out.println("term: " + term +", termFreq = "+termFreq+", docCount = "+docCount);

        int docsLength = Math.min(topDocs.scoreDocs.length, MAX_RESULTS);
        JSONArray jsonArray = new JSONArray();
        for(int i = 0; i<docsLength; i++) {
            Document doc = indexSearcher.doc(topDocs.scoreDocs[i].doc);
            System.out.println("hi");
        }

    }

    /**
     * This function builds the eastern term files
     * Makes a lucene query using the search term (typically from a corpus) and queries the index (typically built by a json file used via scraping)
     * Once the function is complete, it adds the term and related matches from the index into a hashmap entry:
     * hashEast.put(term, jsonArray);
     *
     * @param term
     * @param boolVal
     * @throws IOException
     * @throws ParseException
     * @throws org.apache.lucene.queryparser.surround.parser.ParseException
     */
    @Test(dataProvider = "corpus")
    public void testCreateTermFilesEastern(String term, Object boolVal) throws IOException, ParseException, org.apache.lucene.queryparser.surround.parser.ParseException {
        Path path = new File(INDEX_PATH).toPath();
        Directory indexDirectory = FSDirectory.open(path);
        IndexReader indexReader = DirectoryReader.open(indexDirectory);
        final IndexSearcher indexSearcher = new IndexSearcher(indexReader);

        Query q, queryWord;

        Analyzer analyzer = new SimpleAnalyzer();

        HashMap<String,Float> boosts = new HashMap<String,Float>();
        //boosts.put(LuceneIndexWriter.FIELD_ENGLISH_WORD, 30.0f);
        //boosts.put(LuceneIndexWriter.FIELD_ENGLISH_SHORT, 2.0f);
        MultiFieldQueryParser queryParser = new MultiFieldQueryParser(
                new String[] {LuceneIndexWriter.FIELD_ENGLISH_SHORT, LuceneIndexWriter.FIELD_ENGLISH},
                analyzer, boosts);
        q = queryParser.parse(term);

        BooleanQuery.Builder queryBuilder = new BooleanQuery.Builder();
        queryBuilder.add(new TermQuery(new Term(LuceneIndexWriter.FIELD_ENGLISH_WORD, term)), BooleanClause.Occur.SHOULD);
        queryBuilder.add(q, BooleanClause.Occur.SHOULD);

        TopDocs topDocs = indexSearcher.search(queryBuilder.build(), MAX_RESULTS);


        Term termInstance = new Term("english_short", term);
        long termFreq = indexReader.totalTermFreq(termInstance);
        long docCount = indexReader.docFreq(termInstance);
        //System.out.println("term: " + term +", termFreq = "+termFreq+", docCount = "+docCount);

        int docsLength = Math.min(topDocs.scoreDocs.length, MAX_RESULTS);
        JSONArray jsonArray = new JSONArray();
        for(int i = 0; i<docsLength; i++){
            Document doc = indexSearcher.doc(topDocs.scoreDocs[i].doc);
            //System.out.print(i + " :\t" + topDocs.scoreDocs[i].score);
            //deal with hyphenation
            //if(!doc.get(LuceneIndexWriter.FIELD_ENGLISH_WORD).contains("-")){
                String englishWord = doc.get(LuceneIndexWriter.FIELD_ENGLISH_WORD);
                String searchKey = doc.get("searchkey");
                //System.out.print("\tenglish_word " + englishWord);
                //System.out.print("\tsearchkey " + searchKey );
                //System.out.print("\teast " + doc.get("east"));
                //System.out.print("\tenglish " + doc.get("english") +"\n\n");

            JSONObject jsonObject = new JSONObject();
            jsonObject.put(KEY_SEARCHKEY, doc.get("searchkeynum"));
            jsonObject.put("searchkeynum", Integer.valueOf(doc.get("searchkeynum")));
            jsonObject.put("searchkeystr", doc.get("searchkeynum"));
            jsonObject.put("seealso", doc.get("seealso"));
            jsonObject.put("origin", doc.get("origin"));
            jsonObject.put("dialect", doc.get("dialect"));
            jsonObject.put("root", doc.get("root"));
            jsonObject.put("semantics", doc.get("semantics"));
            jsonObject.put("source", doc.get("sourceref"));
            jsonObject.put(KEY_EAST, doc.get(KEY_EAST));
            jsonObject.put(KEY_WEST, doc.get("west_western"));
            jsonObject.put("west_western", doc.get("west_western"));
            String phonetic = doc.get(KEY_PHONETIC);
            phonetic = new HtmlToPlainText().getPlainText(Jsoup.parse(phonetic));
            jsonObject.put(KEY_PHONETIC, phonetic);
            String phonetic_west = doc.get("phonetic_west");
            phonetic_west = new HtmlToPlainText().getPlainText(Jsoup.parse(phonetic_west));
            jsonObject.put("phonetic_west",doc.get("phonetic_west"));

            jsonObject.put(KEY_ENGLISH, doc.get(KEY_ENGLISH));

            String audioArr = doc.get(KEY_AUDIO);
            if(audioArr!=null){
                audioArr = audioArr.replace("[","").replace("]","").replace("\"","").replace("\"","").replace(".\\","").replace("\\","");
                //System.out.println(audioArr);
            }

            if(audioArr!=null && audioArr.length()==0)audioArr = null;
            jsonObject.put(KEY_AUDIO, audioArr);

            //jsonObject.put(KEY_DEFINITION_HTML, doc.get(KEY_DEFINITION_HTML));
            String[] definitions = doc.get(KEY_ENGLISH).split(";");
            JSONArray definitionsArr = new JSONArray();
            definitionsArr.addAll(new ArrayList<String>(Arrays.asList(definitions)));
            jsonObject.put(KEY_DEFINITION_ARR, definitionsArr);
            jsonObject.put(KEY_BOOST, topDocs.scoreDocs[i].score);
            jsonObject.put(KEY_ENGLISH_SHORT, doc.get(LuceneIndexWriter.FIELD_ENGLISH_SHORT));
            jsonObject.put(KEY_PART_OF_SPEECH, doc.get(KEY_PART_OF_SPEECH));
            String english_orig = doc.get("english_orig");
            String[] origArr = english_orig.replaceFirst("\\[","").split(", ");
            JSONArray origArrs = new JSONArray();
            origArrs.addAll(Arrays.asList(origArr));
            jsonObject.put("english_orig", origArrs);

            JSONArray cfArr = new JSONArray();
            String cf = doc.get(KEY_CF);
            String[] cfStringArr = cf.split(",");
            cfArr.addAll(new ArrayList<String>(Arrays.asList(cfStringArr)));
            jsonObject.put(KEY_CF, cfArr);
            jsonArray.add(jsonObject);
            //}
        }
        if(jsonArray.size()>0){
            if(shouldWriteToFile){
                try (FileWriter file = new FileWriter(DIR_TARGET + "/" + term + ".json")) {
                    file.write(jsonArray.toJSONString());
                    //System.out.println("Successfully Copied JSON Object to File...");
                    //System.out.println("\nJSON Array: " + jsonArray);
                }
            }else {
                hashEast.put(term, jsonArray);
            }
        }else {
            System.out.println("no entries for term " + term);
        }
        //System.out.println(indexReader.numDocs());
    }

    //TODO: need to add a function to read from the term files eastern

    @AfterClass
    public void doComparison(){
        System.out.println("in doComparison");
        ConcurrentMap<String, JSONArray> newEntries = new ConcurrentHashMap<>();

        int countPerfectMatch = 0;
        int countCloseMatch = 0;
        int countLowMatch = 0;
        int countNoMatch = 0;

        Set<String> keysEast = hashEast.keySet();
        Set<String> keysWest = hashWest.keySet();

        for(String term : keysWest){
            JSONArray westArray = hashWest.get(term);
            JSONArray eastArray = hashEast.get(term);

            boolean foundMatch = false;

            for(int i = 0 ; i < westArray.size(); i++){
                System.out.println("term " + term);
                if(eastArray==null)break;
                for(int j = 0 ; j < eastArray.size(); j++){
                    JSONObject west = (JSONObject)westArray.get(i);
                    JSONObject east = (JSONObject)eastArray.get(j);

                    String west_western = (String)west.get(KEY_WEST);
                    String east_west = (String)east.get(KEY_WEST);

                    /*
                     * doing something interesting here
                     * we are using the WESTERN dialect (Assyrian text) from the western dictionary (sfarmele.de) and comparing that
                      * to the WESTERN dialect (Assyrian text) that we grabbed from the eastern dictionary website (assyrianlanguages.org)
                      * The result is a string similarity score
                      * eg (Western text from sfarmele.de) "ܟܬ݂ܳܒܳܐ" VS "ܟܬܳܒ݂ܳܐ" (Western text from assyrianlanguages.org)
                     */
                    double similarityScore = 0.00;
                    try{
                      similarityScore  = new JaroWinkler().similarity(west_western, east_west);
                    }catch(Exception e){
                        System.out.println("similarity error");
                        e.printStackTrace();
                    }

                    if(similarityScore == 1){
                        east.put(KEY_WEST_WESTERN, west_western);
                        east.put(KEY_BOOST, new Float(100));
                        east.put(KEY_PHONETIC_WEST, west.get(KEY_PHONETIC_WEST));
                        east.put(KEY_AUDIO_WEST, west.get(KEY_AUDIO_WEST));
                        foundMatch = true;
                        countPerfectMatch++;
                    }else if(similarityScore>=0.96){
                        try{
                            Float currentScore = (Float)east.get(KEY_BOOST);
                            if(currentScore >= similarityScore*100.0){
                                //don't replace
                                System.out.println("not replacing");
                            }else{
                                east.put(KEY_WEST_WESTERN, west_western);
                                east.put(KEY_BOOST, new Float(similarityScore * 100.00));
                                east.put(KEY_PHONETIC_WEST, west.get(KEY_PHONETIC_WEST));
                                east.put(KEY_AUDIO_WEST, west.get(KEY_AUDIO_WEST));
                                foundMatch = true;
                                countCloseMatch++;
                            }
                        }catch(Exception e){
                            e.printStackTrace();
                        }
                    }else if(similarityScore>=0.94 && j < 3){
                        try{
                            Float currentScore = (Float)east.get(KEY_BOOST);
                            if(currentScore >= similarityScore*100.0){
                                //don't replace
                                System.out.println("not replacing");
                            }else {
                                east.put(KEY_WEST_WESTERN, west_western);
                                east.put(KEY_BOOST, new Float(similarityScore * 100.00));
                                east.put(KEY_PHONETIC_WEST, west.get(KEY_PHONETIC_WEST));
                                east.put(KEY_AUDIO_WEST, west.get(KEY_AUDIO_WEST));
                                foundMatch = true;
                                countLowMatch++;
                            }
                        }catch (Exception e){
                            e.printStackTrace();
                        }
                    }
                }
            }

            if(!foundMatch && westArray.size()>0){
                logger.debug("couldn't find match for term " + term);
                countNoMatch++;

                if(term.length()>=4){
                    JSONArray entry = new JSONArray();
                    for(int i = 0 ; i< westArray.size(); i++){
                        searchKeyWest++;
                        JSONObject west = (JSONObject)westArray.get(i);
                        west.put(KEY_WEST_WESTERN, west.get(KEY_WEST));
                        west.put(KEY_BOOST, new Float(10));
                        west.put(KEY_SEARCHKEY, searchKeyWest);
                        west.put(KEY_ENGLISH_SHORT, term);
                        west.put(KEY_ENGLISH, term);
                        ArrayList<String> definitionArr = new ArrayList<>();
                        definitionArr.add(term);
                        west.put(KEY_DEFINITION_ARR, definitionArr);
                        entry.add(west);
                    }
                    newEntries.put(term, entry);
                }
            }
        }

        System.out.println("Perfect Match: " + countPerfectMatch);
        System.out.println("Close Match: " + countCloseMatch);
        System.out.println("Low Match: " + countLowMatch);
        System.out.println("No Match: " + countNoMatch);

        Set<String> keysNews = newEntries.keySet();
        for(String term : keysNews){
            if(hashEast.get(term)==null){
                hashEast.put(term,new JSONArray());
            }
            hashEast.get(term).addAll(newEntries.get(term));
        }

        //now write all the files to a directory
        File f = new File(DIR_OUTPUT);
        f.mkdir();
        keysEast = hashEast.keySet();
        for(String term : keysEast){
            try (FileWriter file = new FileWriter(DIR_OUTPUT + "/" + term + ".json")) {
                file.write(hashEast.get(term).toJSONString());
                //System.out.println("Successfully Copied JSON Object to File...");
                //System.out.println("\nJSON Array: " + jsonArray);
            }catch(Exception e ){
                System.out.println("error writing term to file " + term);
                e.printStackTrace();
            }
        }

    }

    @DataProvider(name = "searches")
    public static Object[][] searchTermss() {
        return new Object[][] {{"heater", false}, };
    }

    @DataProvider(name = "search")
    public static Object[][] searchTerms() {
        return new Object[][] {{"samaritan", false}, {"man", true}, {"woman", true},{"tea", false}, {"banana", true}, {"beta", false}, {"into", true}, {"incognito", false},{"manifesto", false},{"water", true},{"book", true}, {"father", false},{"boy", false}, {"sargon", true}, {"king", false}, {"donkey", true},
                {"walk", true},{"heater", true}, {"penis", false},{"dick", false}, {"cock", true}, {"ass", false}, {"slut", true},
                {"who", true},{"butt", true}, {"happy", false},{"dress", false}, {"funny", true}, {"sexy", false}, {"sex", true},
                {"tooth", true},{"eye", true}, {"gold", false},{"grandmother", false}, {"rock", true}, {"country", false}, {"flag", true},
                {"fag", true},{"bitch", true}, {"cunt", false},{"angel", false}, {"diamond", true}, {"bridge", false}, {"wind", true},
                {"elephant",true},{"monkey",true},{"gorilla",true},{"cat",false},{"dog",false}, {"prayer", false}, {"bible", false}};
    }

    @DataProvider(name = "corpus", parallel = true)
    public Iterator<Object[]> corpusTerms() throws Exception {
        List<String[]> lines = new FileReaderCSV().parseCSVFile(termsFile);

        List<Object[]> terms = Collections.synchronizedList(new ArrayList<Object []>());

        for(String[] line : lines) {
            terms.add(new Object[]{line[1],null});
        }

        return terms.iterator();
    }

    @Test
    public void testSyriac() throws Exception{
        loadJsonFiles(DIR_WEST);
    }

    public void loadJsonFiles(String directory) throws Exception{
        File dir = new File(directory);
        File [] files = dir.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File dir, String name) {
                return name.endsWith(".json");
            }
        });

        for (File jsonFile : files) {
            String term = jsonFile.getName().split(".json")[0];
            hashWest.put(term,getJSONArrayFromFile(jsonFile));
        }
    }

    public JSONArray getJSONArrayFromFile(File file) throws Exception{
        if(file.length()==0)return new JSONArray();
        JSONParser parser = new JSONParser();

        Object obj = null;
        try{
            obj = parser.parse(new FileReader(file));
        }catch(Exception e){
            System.out.println("found error with file " + file);
            throw new Exception(e);
        }
        JSONArray jsonArray = (JSONArray) obj;
        return jsonArray;
    }
}
