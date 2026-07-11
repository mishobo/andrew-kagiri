package com.school.util;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Shared list export: the same rows go to CSV (Apache Commons) or a generic
 * tabular PDF, selected by the {@code format} request parameter.
 */
@Component
public class ListExporter {

    private final PdfGenerator pdfGenerator;

    public ListExporter(PdfGenerator pdfGenerator) {
        this.pdfGenerator = pdfGenerator;
    }

    public <T> void write(HttpServletResponse response, String format, String filename, String title,
                          String schoolName, List<String> headers, List<T> items,
                          Function<T, List<Object>> rowMapper) {
        if ("pdf".equalsIgnoreCase(format)) {
            List<List<String>> rows = items.stream()
                    .map(item -> rowMapper.apply(item).stream()
                            .map(cell -> cell != null ? String.valueOf(cell) : "")
                            .toList())
                    .toList();
            byte[] pdf = pdfGenerator.render("pdf/list", Map.of(
                    "title", title,
                    "subtitle", schoolName + " · Generated " + LocalDate.now(),
                    "headers", headers,
                    "rows", rows));
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "inline; filename=\"" + filename + ".pdf\"");
            try {
                response.getOutputStream().write(pdf);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        } else {
            CsvExporter.write(response, filename + ".csv", headers, items, rowMapper);
        }
    }
}
