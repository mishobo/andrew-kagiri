package com.school.util;

import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.function.Function;

public final class CsvExporter {

    private CsvExporter() {
    }

    public static <T> void write(HttpServletResponse response, String filename,
                                 List<String> headers, List<T> rows,
                                 Function<T, List<Object>> rowMapper) {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(headers.toArray(String[]::new))
                .build();
        try (CSVPrinter printer = new CSVPrinter(response.getWriter(), format)) {
            for (T row : rows) {
                printer.printRecord(rowMapper.apply(row));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
