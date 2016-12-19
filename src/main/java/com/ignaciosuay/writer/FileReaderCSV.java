package com.ignaciosuay.writer;

import com.opencsv.CSVParser;
import com.opencsv.CSVReader;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by sogwiz on 12/12/16.
 */
public class FileReaderCSV {


    public List<String[]> parseCSVFile(String filename) throws Exception {
        System.out.println("Reading file " + filename);
        InputStream jsonFile =  getClass().getResourceAsStream(filename);
        //skip the first line
        //CSVReader reader = new CSVReader(new java.io.FileReader(filename), CSVParser.DEFAULT_SEPARATOR, CSVParser.DEFAULT_QUOTE_CHARACTER, 1);

        CSVReader reader = new CSVReader(new java.io.InputStreamReader(jsonFile), CSVParser.DEFAULT_SEPARATOR, CSVParser.DEFAULT_QUOTE_CHARACTER, 1);
        return  reader.readAll();
    }
}
