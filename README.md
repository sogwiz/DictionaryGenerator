# DictionaryGenerator

DictionaryGenerator is a Java-based application designed to build, manage, and cross-reference a digital dictionary. It utilizes the power of the Apache Lucene search library for efficient indexing and searching, and compares different dictionary sources using string similarity algorithms. The primary goal is to combine and validate "Eastern" and "Western" dialect entries into a single, comprehensive dictionary.

## Features

- Lucene Indexing: Creates a highly-tuned Lucene search index from a JSON data source, with field boosting to prioritize important dictionary fields
- Data Filtering: Allows for selective indexing of new entries using a CSV file filter.
- Data Cleaning: Automatically converts HTML-formatted definitions to plain text using Jsoup to ensure clean, searchable content.
- Cross-Dialect Comparison: Compares dictionary entries from two different sources (Eastern and Western dialects) using the Jaro-Winkler string similarity algorithm.
- Enriched Output: Generates an enriched dictionary output in JSON format, including similarity scores and combined entries from both sources
- Test-Driven Workflow: The entire process is orchestrated through a TestNG test suite, which can be run as a standalone application.

## How it works

The core of this project is the LuceneIndexWriterTest.java class, which acts as the main application runner. The workflow proceeds in three main stages:

1. Indexing the Eastern Dialect:

The LuceneIndexWriterTest calls the LuceneIndexWriter to read a master JSON file (e.g., from a web scraper).

It uses a custom FileReaderCSV utility to optionally filter the data, ensuring only new entries are processed.

The LuceneIndexWriter then builds a Lucene index from this data, with specific fields like english_short and english_1word (beginning of the English definition) receiving a higher "boost" to improve search relevance.
- english_1word (Boost 50): Highest relevance for exact, first-word matches. For example, if you search for "book" documents where "book" is the first word of the English definition will be ranked much higher than all other matches. 
- english_short (Boost 10): High relevance for matches within the first few words.
- english (Default Boost): Standard relevance for matches anywhere else in the definition. This field is not explicitly boosted. It's added as a TextField with Field.Store.YES, which means it uses Lucene's default scoring algorithm (TF-IDF or BM25, depending on the Lucene version) but has a boost of 1.0 by default.

2. Loading the Western Dialect and Cross-Referencing:

The application loads pre-existing JSON files representing the Western dialect from a specified directory.

It then iterates through a list of terms (from a corpus file) and queries the newly-created Lucene index to find matching Eastern dialect entries.

3. Comparison and Merging:

After all entries are loaded, the application compares the Eastern and Western entries.

It uses the Jaro-Winkler algorithm to calculate a similarity score between the Assyrian text from both sources.

Based on the score, it merges the data, adding phonetic information and audio links from the Western source to the Eastern entries. Entries with no match are flagged or added as new.

The final, combined dictionary is written as a set of individual JSON files, one for each term, to a designated output directory.

## Usage

### Build

To build the project, run:

```sh
mvn clean package -DskipTests
```

This will generate a fat JAR including test dependencies, as configured in [pom.xml](pom.xml) and [src/main/assembly/assembly.xml](src/main/assembly/assembly.xml).

### Run

To create and merge dictionary indexes, run the main test class:

```sh
java -DDIR_WEST=src/test/resources/syriac20k \
     -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out3.json \
     -DINDEX_PATH=/tmp/indexDir \
     -DDIR_OUTPUT=/tmp/dictionary \
     -jar target/AssyrianDictGen-1.0-SNAPSHOT-fat-tests.jar
```

#### Example JVM Debugging

```sh
java -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=1044 \
     -DFILE_INPUT=/Users/sargonbenjamin/dev/playground/scraper_assyrian/out3.json \
     -DDIR_WEST=src/test/resources/syriac20k \
     -DINDEX_PATH=/tmp/indexDir \
     -DDIR_OUTPUT=/tmp/dictionary \
     -jar target/AssyrianDictGen-1.0-SNAPSHOT-fat-tests.jar
```

## Configuration

Main configuration options (set via JVM properties):

- `DIR_WEST`: Path to Western dialect indvidual JSON files (e.g., `src/test/resources/syriac20k`)
- `FILE_INPUT`: The full path to the main JSON file containing the Eastern dialect dictionary data
- `INDEX_PATH`: Output directory for Lucene index. This will be overwritten on each run.
- `DIR_OUTPUT`: Output directory for merged dictionary JSON files

## References

For more details, see [Apache Lucene and JSON indexing](https://ignaciosuay.com/getting-started-with-lucene-and-json-indexing/) 