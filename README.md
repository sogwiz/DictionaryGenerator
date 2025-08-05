DictionaryGenerator
============

This project shows how to index JSON objects using Lucene core. 
1. Creates the Eastern Dialect index from the searchterms.json file for the eastern dialect
- LuceneIndexWriterTest.testWriteIndex()
-- Inputs: The json file generated from the Eastern Dialect crawler program 
-- Output: Index directory
2. It can then smartly combine the eastern index and western terms into a meaningful dictionary that is ready to upload
- LuceneIndexWriterTest.testCreateTermFilesEastern()
3. Run the LuceIndexWriterTest.java as a test class and it will merge the east and west into a dictionary folder with a json file for each term


Run configuration
```
-ea -DDIR_WEST=src/test/resources/syriac20k -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out3.json -DINDEX_PATH=/tmp/indexDir
```


```
java -DDIR_WEST=../src/test/resources/syriac20k -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out6.json -DINDEX_PATH=/tmp/indexDir -jar AssyrianDictGen-1.0-SNAPSHOT-fat-tests.jar 
```
If you would like more information about this project, please visit my blog: 

http://ignaciosuay.com/getting-started-with-lucene-and-json-indexing/

Jar file execution
```
java -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out3.json -DDIR_WEST=/Users/sargonbenjamin/dev/playground/DictionaryGenerator/src/test/resources/syriac20k -DINDEX_PATH=/tmp/indexDir -DDIR_OUTPUT=/tmp/dictionary -jar target/AssyrianDictGen-1.0-SNAPSHOT-fat-tests.jar

With debugging (Must have this at the beginning): -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=1044 
 
```

To run in debug mode:
java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=1044 -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out3.json -DDIR_WEST=/Users/sargonbenjamin/dev/playground/DictionaryGenerator/src/test/resources/syriac20k -DINDEX_PATH=/tmp/indexDir -DDIR_OUTPUT=/tmp/dict -jar target/AssyrianDictGen-1.0-SNAPSHOT-fat-tests.jar


Build
```
mvn package -DskipTests

```