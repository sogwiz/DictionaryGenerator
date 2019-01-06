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

If you would like more information about this project, please visit my blog: 

http://ignaciosuay.com/getting-started-with-lucene-and-json-indexing/


