package com.ignaciosuay.writer;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.opencsv.CSVParser;
import com.opencsv.CSVReader;

/**
 * Created by sogwiz on 12/12/16.
 */
public class FileReaderCSV {

    public static void main (String args[]) throws Exception{
        FileReaderCSV fileReaderCSV = new FileReaderCSV();
        List<String[]> entriesToAdd = fileReaderCSV.parseCSVFile("/Users/sargonbenjamin/dev/playground/scraper_assyrian/scraper_assyrian/updaternewentries.csv");
        List<Integer> entries = entriesToAdd.stream().filter(line -> line[1].equals("F")).map(e -> e[0]).map(f -> Integer.valueOf(f)).collect(Collectors.toList());

        Set<Integer> entriesSet = new HashSet<>(entries);
        System.out.println("hi");
    }

    public Set<Long> getNewEntries (String filename) throws Exception{
        List<String[]> entriesToAdd = parseCSVFile(filename);
        List<Long> entries = entriesToAdd.stream().filter(line -> line[1].equals("F")).map(e -> e[0]).map(f -> Long.valueOf(f)).collect(Collectors.toList());

        Set<Long> entriesSet = new HashSet<>(entries);
        return entriesSet;
    }

    public List<String[]> parseCSVFile(String filename) throws Exception {
        System.out.println("Reading file " + filename);

        CSVReader reader;
        //if the file only has 1 slash, then let's first try loading it from resources
        if(filename.split("/").length==2){
            System.out.println("Reading from RESOURCES");
            InputStream resourceFile =  getClass().getResourceAsStream(filename);
            reader = new CSVReader(new java.io.InputStreamReader(resourceFile), CSVParser.DEFAULT_SEPARATOR, CSVParser.DEFAULT_QUOTE_CHARACTER, 1);
        }else{
            System.out.println("READING FULL FILE");
            //skip the first line
            reader = new CSVReader(new java.io.FileReader(filename), CSVParser.DEFAULT_SEPARATOR, CSVParser.DEFAULT_QUOTE_CHARACTER, 1);
        }

        return  reader.readAll();
    }
}
