package com.workdiary.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.opencsv.CSVWriter;
import com.workdiary.model.WorkLog;
import com.workdiary.repository.WorkLogRepository;
import org.springframework.stereotype.Service;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExportService {

    private final WorkLogRepository workLogRepository;

    public ExportService(WorkLogRepository workLogRepository) {
        this.workLogRepository = workLogRepository;
    }

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // ─── PDF EXPORT ───────────────────────────────────────────────────────────

    public byte[] exportToPdf(LocalDate startDate, LocalDate endDate) throws DocumentException {
        List<WorkLog> logs;
        if (startDate != null && endDate != null) {
            logs = workLogRepository.findByLogDateBetweenOrderByLogDateDesc(startDate, endDate);
        } else {
            logs = workLogRepository.findAllByOrderByLogDateDesc();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 60, 60);
        PdfWriter.getInstance(document, baos);

        document.open();

        // Title
        Font titleFont = new Font(Font.FontFamily.HELVETICA, 22, Font.BOLD, new BaseColor(30, 30, 60));
        Font dateFont = new Font(Font.FontFamily.HELVETICA, 13, Font.BOLD, new BaseColor(80, 80, 160));
        Font labelFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, new BaseColor(100, 100, 100));
        Font bodyFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.DARK_GRAY);
        Font tagFont = new Font(Font.FontFamily.HELVETICA, 9, Font.ITALIC, new BaseColor(60, 120, 200));

        Paragraph title = new Paragraph("📓 IT Work Diary", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(5);
        document.add(title);

        String rangeStr = (startDate != null && endDate != null)
                ? startDate.format(DATE_FMT) + " – " + endDate.format(DATE_FMT)
                : "All Entries";
        Paragraph subtitle = new Paragraph(rangeStr, labelFont);
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(20);
        document.add(subtitle);

        // Divider line
        document.add(Chunk.NEWLINE);

        for (WorkLog log : logs) {
            // Date header
            Paragraph datePara = new Paragraph(
                    "📅  " + log.getLogDate().format(DATE_FMT) +
                            (log.getMood() != null ? "  [" + log.getMood().toUpperCase() + "]" : ""),
                    dateFont);
            datePara.setSpacingBefore(15);
            datePara.setSpacingAfter(5);
            document.add(datePara);

            // Summary
            if (log.getSummary() != null) {
                document.add(new Paragraph("Summary:", labelFont));
                Paragraph summaryPara = new Paragraph(log.getSummary(), bodyFont);
                summaryPara.setIndentationLeft(15);
                summaryPara.setSpacingAfter(5);
                document.add(summaryPara);
            }

            // Raw content
            document.add(new Paragraph("Raw Notes:", labelFont));
            Paragraph rawPara = new Paragraph(log.getRawContent(), bodyFont);
            rawPara.setIndentationLeft(15);
            rawPara.setSpacingAfter(5);
            document.add(rawPara);

            // Tags
            if (log.getTags() != null && !log.getTags().isEmpty()) {
                Paragraph tagsPara = new Paragraph("Tags: " + log.getTags().replace(",", "  •  "), tagFont);
                tagsPara.setIndentationLeft(15);
                tagsPara.setSpacingAfter(10);
                document.add(tagsPara);
            }

            document.add(Chunk.NEWLINE);
        }

        document.close();
        return baos.toByteArray();
    }

    // ─── CSV EXPORT ───────────────────────────────────────────────────────────

    public byte[] exportToCsv(LocalDate startDate, LocalDate endDate) throws IOException {
        List<WorkLog> logs;
        if (startDate != null && endDate != null) {
            logs = workLogRepository.findByLogDateBetweenOrderByLogDateDesc(startDate, endDate);
        } else {
            logs = workLogRepository.findAllByOrderByLogDateDesc();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        OutputStreamWriter osw = new OutputStreamWriter(baos);
        CSVWriter writer = new CSVWriter(osw);

        // Header
        writer.writeNext(new String[] { "Date", "Summary", "Raw Content", "Tags", "Mood", "Created At" });

        // Rows
        for (WorkLog log : logs) {
            writer.writeNext(new String[] {
                    log.getLogDate().format(DATE_FMT),
                    log.getSummary() != null ? log.getSummary() : "",
                    log.getRawContent(),
                    log.getTags() != null ? log.getTags() : "",
                    log.getMood() != null ? log.getMood() : "",
                    log.getCreatedAt().toString()
            });
        }

        writer.close();
        return baos.toByteArray();
    }
}
