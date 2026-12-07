package com.smartcampus.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartcampus.model.AttendanceRecord;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.Student;
import com.smartcampus.util.AppConfig;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generates branded PDF reports: academic transcripts, attendance reports and
 * one-page student summaries.
 */
public final class ReportService {

    private static final Color NAVY = new Color(15, 23, 42);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color PRIMARY = new Color(79, 70, 229);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color SOFT = new Color(248, 250, 252);
    private static final Color GREEN = new Color(4, 120, 87);
    private static final Color AMBER = new Color(180, 83, 9);
    private static final Color RED = new Color(185, 28, 28);

    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_STAMP = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm");

    /** Builds a PDF academic transcript for a student and returns its path. */
    public Path transcript(Student student, List<GradeRecord> grades) throws IOException {
        Path path = reportPath("transcript", student);
        Document document = new Document(PageSize.A4, 42, 42, 48, 54);
        try (OutputStream out = Files.newOutputStream(path)) {
            try {
                PdfWriter.getInstance(document, out);
                document.addTitle("Academic Transcript - " + student.fullname());
                document.addAuthor(AppConfig.appName());
                document.open();

                addHeader(document, "Academic Transcript",
                        "Official record of results and cumulative grade point average");
                addStudentInfo(document, student);

                List<GradeRecord> sorted = new ArrayList<>(grades);
                sorted.sort(Comparator.comparing(GradeRecord::academicSession)
                        .thenComparing(GradeRecord::semester)
                        .thenComparing(GradeRecord::courseCode));

                if (sorted.isEmpty()) {
                    document.add(spacer(10));
                    document.add(new Paragraph("No results have been recorded for this student yet.",
                            font(10, Font.NORMAL, MUTED)));
                } else {
                    Map<String, List<GradeRecord>> bySemester = new TreeMap<>();
                    for (GradeRecord grade : sorted) {
                        bySemester.computeIfAbsent(grade.semesterLabel(), key -> new ArrayList<>()).add(grade);
                    }
                    for (Map.Entry<String, List<GradeRecord>> entry : bySemester.entrySet()) {
                        addSemesterTable(document, entry.getKey(), entry.getValue());
                    }
                }

                GpaService.GpaResult cgpa = GpaService.calculate(sorted);
                document.add(spacer(14));
                document.add(sectionHeading("Cumulative record"));
                PdfPTable summary = new PdfPTable(new float[]{1.4f, 1f, 1.4f, 1f});
                summary.setWidthPercentage(100);
                summary.setSpacingBefore(6);
                addSummaryCell(summary, "Total credit units", String.valueOf(cgpa.units()), false);
                addSummaryCell(summary, "Total grade points", format(cgpa.points()), false);
                addSummaryCell(summary, "CGPA", cgpa.hasGrades() ? cgpa.gpaLabel() + " / 5.00" : "—", true);
                addSummaryCell(summary, "Classification",
                        cgpa.hasGrades() ? cgpa.classification() : "No results", true);
                document.add(summary);

                addFooter(document);
                document.close();
            } catch (com.lowagie.text.DocumentException e) {
                throw new IOException("Could not generate the transcript: " + e.getMessage(), e);
            }
        }
        return path;
    }

    /** Builds a PDF attendance report with per-course summaries. */
    public Path attendanceReport(Student student, List<AttendanceSummary> summaries,
                                 List<AttendanceRecord> records) throws IOException {
        Path path = reportPath("attendance", student);
        Document document = new Document(PageSize.A4, 42, 42, 48, 54);
        try (OutputStream out = Files.newOutputStream(path)) {
            try {
                PdfWriter.getInstance(document, out);
                document.addTitle("Attendance Report - " + student.fullname());
                document.addAuthor(AppConfig.appName());
                document.open();

                addHeader(document, "Attendance Report",
                        "Per-course attendance percentages and the complete check-in log");
                addStudentInfo(document, student);

                AttendanceService.Overall overall = AttendanceService.overall(summaries);
                document.add(spacer(10));
                document.add(sectionHeading("Course summary"));
                if (summaries.isEmpty()) {
                    document.add(new Paragraph("No attendance has been recorded for this student yet.",
                            font(10, Font.NORMAL, MUTED)));
                } else {
                    PdfPTable table = new PdfPTable(new float[]{1.7f, 1.4f, 0.9f, 0.9f, 0.9f, 1.2f});
                    table.setWidthPercentage(100);
                    table.setSpacingBefore(6);
                    table.setHeaderRows(1);
                    addHeaderCell(table, "Course");
                    addHeaderCell(table, "Title");
                    addHeaderCell(table, "Held");
                    addHeaderCell(table, "Present");
                    addHeaderCell(table, "Late");
                    addHeaderCell(table, "Attendance");
                    for (AttendanceSummary summary : summaries) {
                        addCell(table, summary.courseCode(), Element.ALIGN_LEFT, false);
                        addCell(table, summary.courseTitle(), Element.ALIGN_LEFT, false);
                        addCell(table, String.valueOf(summary.total()), Element.ALIGN_CENTER, false);
                        addCell(table, String.valueOf(summary.present()), Element.ALIGN_CENTER, false);
                        addCell(table, String.valueOf(summary.late()), Element.ALIGN_CENTER, false);
                        addCell(table, summary.percentageLabel() + "  (" + summary.attended() + "/"
                                        + summary.total() + ")", Element.ALIGN_CENTER,
                                summary.percentage() < 75);
                    }
                    addTotalRow(table, overall);
                    document.add(table);
                }

                document.add(spacer(16));
                document.add(sectionHeading("Attendance log"));
                if (records.isEmpty()) {
                    document.add(new Paragraph("No individual attendance entries to show.",
                            font(10, Font.NORMAL, MUTED)));
                } else {
                    PdfPTable table = new PdfPTable(new float[]{1.4f, 1.5f, 2.8f, 1f, 1.3f});
                    table.setWidthPercentage(100);
                    table.setSpacingBefore(6);
                    table.setHeaderRows(1);
                    addHeaderCell(table, "Date");
                    addHeaderCell(table, "Code");
                    addHeaderCell(table, "Course");
                    addHeaderCell(table, "Status");
                    addHeaderCell(table, "Marked by");
                    for (AttendanceRecord record : records) {
                        addCell(table, record.date().toString(), Element.ALIGN_LEFT, false);
                        addCell(table, record.courseCode(), Element.ALIGN_LEFT, false);
                        addCell(table, record.courseTitle(), Element.ALIGN_LEFT, false);
                        addCell(table, record.status().label(), Element.ALIGN_CENTER, false);
                        addCell(table, record.markedBy(), Element.ALIGN_LEFT, false);
                    }
                    document.add(table);
                }

                document.add(spacer(12));
                Paragraph note = new Paragraph("Policy: late arrivals are counted as attended. "
                        + "A minimum of 75% attendance is required for each course.", font(8.5f, Font.ITALIC, MUTED));
                document.add(note);

                addFooter(document);
                document.close();
            } catch (com.lowagie.text.DocumentException e) {
                throw new IOException("Could not generate the attendance report: " + e.getMessage(), e);
            }
        }
        return path;
    }

    /** Builds a one-page PDF summary of a student's academic standing. */
    public Path studentSummary(Student student, int registeredCourses, int registeredUnits,
                               List<GradeRecord> grades, List<AttendanceSummary> summaries)
            throws IOException {
        Path path = reportPath("summary", student);
        Document document = new Document(PageSize.A4, 42, 42, 48, 54);
        try (OutputStream out = Files.newOutputStream(path)) {
            try {
                PdfWriter.getInstance(document, out);
                document.addTitle("Student Summary - " + student.fullname());
                document.addAuthor(AppConfig.appName());
                document.open();

                addHeader(document, "Student Summary",
                        "A one-page academic and attendance overview");
                addStudentInfo(document, student);

                GpaService.GpaResult cgpa = GpaService.calculate(grades);
                AttendanceService.Overall overall = AttendanceService.overall(summaries);

                PdfPTable kpis = new PdfPTable(new float[]{1, 1, 1, 1});
                kpis.setWidthPercentage(100);
                kpis.setSpacingBefore(14);
                addKpi(kpis, "CGPA", cgpa.hasGrades() ? cgpa.gpaLabel() + " / 5.00" : "—",
                        cgpa.hasGrades() ? cgpa.classification() : "No results", true);
                addKpi(kpis, "Attendance", overall.total() > 0 ? overall.percentageLabel() : "—",
                        overall.total() > 0
                                ? overall.attended() + " of " + overall.total() + " classes"
                                : "No classes yet",
                        overall.total() == 0 || overall.percentage() >= 75);
                addKpi(kpis, "Registered courses", String.valueOf(registeredCourses),
                        registeredUnits + " credit units", true);
                addKpi(kpis, "Graded units", String.valueOf(cgpa.units()),
                        grades.size() + " recorded results", true);
                document.add(kpis);

                document.add(spacer(16));
                document.add(sectionHeading("Results"));
                if (grades.isEmpty()) {
                    document.add(new Paragraph("No results recorded yet.", font(10, Font.NORMAL, MUTED)));
                } else {
                    PdfPTable table = new PdfPTable(new float[]{1.1f, 3f, 0.8f, 0.8f, 0.8f, 0.8f});
                    table.setWidthPercentage(100);
                    table.setSpacingBefore(6);
                    table.setHeaderRows(1);
                    addHeaderCell(table, "Code");
                    addHeaderCell(table, "Course");
                    addHeaderCell(table, "Units");
                    addHeaderCell(table, "Score");
                    addHeaderCell(table, "Grade");
                    addHeaderCell(table, "Points");
                    for (GradeRecord grade : grades) {
                        addCell(table, grade.courseCode(), Element.ALIGN_LEFT, false);
                        addCell(table, grade.courseTitle(), Element.ALIGN_LEFT, false);
                        addCell(table, String.valueOf(grade.creditUnit()), Element.ALIGN_CENTER, false);
                        addCell(table, grade.scoreLabel(), Element.ALIGN_CENTER, false);
                        addCell(table, grade.grade(), Element.ALIGN_CENTER, false);
                        addCell(table, String.valueOf(grade.gradePoint()), Element.ALIGN_CENTER, false);
                    }
                    document.add(table);
                }

                document.add(spacer(16));
                document.add(sectionHeading("Attendance by course"));
                if (summaries.isEmpty()) {
                    document.add(new Paragraph("No attendance recorded yet.", font(10, Font.NORMAL, MUTED)));
                } else {
                    PdfPTable table = new PdfPTable(new float[]{1.6f, 1.3f, 0.9f, 1.2f});
                    table.setWidthPercentage(100);
                    table.setSpacingBefore(6);
                    table.setHeaderRows(1);
                    addHeaderCell(table, "Code");
                    addHeaderCell(table, "Course");
                    addHeaderCell(table, "Attended");
                    addHeaderCell(table, "Percentage");
                    for (AttendanceSummary summary : summaries) {
                        addCell(table, summary.courseCode(), Element.ALIGN_LEFT, false);
                        addCell(table, summary.courseTitle(), Element.ALIGN_LEFT, false);
                        addCell(table, summary.attended() + " / " + summary.total(), Element.ALIGN_CENTER, false);
                        addCell(table, summary.percentageLabel(), Element.ALIGN_CENTER,
                                summary.percentage() < 75);
                    }
                    document.add(table);
                }

                if (overall.total() > 0 && overall.percentage() < 75) {
                    document.add(spacer(12));
                    PdfPTable warning = new PdfPTable(1);
                    warning.setWidthPercentage(100);
                    PdfPCell cell = new PdfPCell(new Phrase(
                            "Attendance warning: the overall rate is below the 75% requirement.",
                            font(9.5f, Font.BOLD, AMBER)));
                    cell.setBackgroundColor(new Color(255, 251, 235));
                    cell.setBorderColor(new Color(253, 230, 138));
                    cell.setPadding(9);
                    warning.addCell(cell);
                    document.add(warning);
                }

                addFooter(document);
                document.close();
            } catch (com.lowagie.text.DocumentException e) {
                throw new IOException("Could not generate the student summary: " + e.getMessage(), e);
            }
        }
        return path;
    }

    /** Returns (and creates) the directory where PDFs are written. */
    public Path reportsDirectory() {
        return AppConfig.reportsDirectory();
    }

    /** Adds one semester's grade table to the transcript. */
    private void addSemesterTable(Document document, String semester, List<GradeRecord> grades)
            throws IOException {
        try {
            document.add(spacer(10));
            Paragraph heading = new Paragraph(semester, font(11, Font.BOLD, NAVY));
            heading.setSpacingAfter(4);
            document.add(heading);

            PdfPTable table = new PdfPTable(new float[]{1.1f, 3.3f, 0.8f, 0.9f, 0.9f, 0.9f});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            addHeaderCell(table, "Code");
            addHeaderCell(table, "Course title");
            addHeaderCell(table, "Units");
            addHeaderCell(table, "Score");
            addHeaderCell(table, "Grade");
            addHeaderCell(table, "Points");

            for (GradeRecord grade : grades) {
                addCell(table, grade.courseCode(), Element.ALIGN_LEFT, false);
                addCell(table, grade.courseTitle(), Element.ALIGN_LEFT, false);
                addCell(table, String.valueOf(grade.creditUnit()), Element.ALIGN_CENTER, false);
                addCell(table, grade.scoreLabel(), Element.ALIGN_CENTER, false);
                addCell(table, grade.grade(), Element.ALIGN_CENTER, false);
                addCell(table, String.valueOf(grade.gradePoint()), Element.ALIGN_CENTER, false);
            }

            GpaService.GpaResult semesterGpa = GpaService.calculate(grades);
            PdfPCell label = new PdfPCell(new Phrase(
                    "Semester GPA  ·  " + semesterGpa.units() + " units",
                    font(8.5f, Font.BOLD, NAVY)));
            label.setColspan(5);
            label.setBackgroundColor(SOFT);
            label.setBorderColor(BORDER);
            label.setPadding(7);
            table.addCell(label);
            PdfPCell value = new PdfPCell(new Phrase(semesterGpa.gpaLabel(), font(9, Font.BOLD, PRIMARY)));
            value.setBackgroundColor(SOFT);
            value.setBorderColor(BORDER);
            value.setPadding(7);
            value.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(value);
            document.add(table);
        } catch (com.lowagie.text.DocumentException e) {
            throw new IOException("Could not write the report table: " + e.getMessage(), e);
        }
    }

    /** Adds the branded report header with title, subtitle and timestamp. */
    private void addHeader(Document document, String title, String subtitle) throws IOException {
        try {
            Paragraph institution = new Paragraph(AppConfig.institution().toUpperCase(),
                    font(8.5f, Font.BOLD, PRIMARY));
            institution.setSpacingAfter(3);
            document.add(institution);

            Paragraph heading = new Paragraph(title, font(21, Font.BOLD, NAVY));
            heading.setSpacingAfter(3);
            document.add(heading);

            Paragraph copy = new Paragraph(subtitle, font(9.5f, Font.NORMAL, MUTED));
            copy.setSpacingAfter(10);
            document.add(copy);

            PdfPTable line = new PdfPTable(1);
            line.setWidthPercentage(100);
            PdfPCell cell = new PdfPCell();
            cell.setFixedHeight(3);
            cell.setBackgroundColor(PRIMARY);
            cell.setBorder(Rectangle.NO_BORDER);
            line.addCell(cell);
            document.add(line);
        } catch (com.lowagie.text.DocumentException e) {
            throw new IOException("Could not write the report header: " + e.getMessage(), e);
        }
    }

    /** Adds the student identity block to a report. */
    private void addStudentInfo(Document document, Student student) throws IOException {
        try {
            PdfPTable info = new PdfPTable(new float[]{1.1f, 2.9f, 1.1f, 2.2f});
            info.setWidthPercentage(100);
            info.setSpacingBefore(12);
            addInfoCell(info, "Full name", student.fullname());
            addInfoCell(info, "Matric number", student.matricNo());
            addInfoCell(info, "Department", student.department());
            addInfoCell(info, "Level", student.levelLabel());
            addInfoCell(info, "Email", student.email());
            addInfoCell(info, "Generated", LocalDateTime.now().format(DISPLAY_STAMP));
            addInfoCell(info, "Institution", AppConfig.institution());
            addInfoCell(info, "Report", AppConfig.appName() + " v" + AppConfig.version());
            document.add(info);
        } catch (com.lowagie.text.DocumentException e) {
            throw new IOException("Could not write the student details: " + e.getMessage(), e);
        }
    }

    /** Adds a label/value cell pair to an info table. */
    private void addInfoCell(PdfPTable table, String label, String value) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label.toUpperCase(), font(7.5f, Font.BOLD, MUTED)));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(4);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, font(9.5f, Font.BOLD, NAVY)));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(4);
        table.addCell(valueCell);
    }

    /** Adds a highlighted summary metric cell. */
    private void addSummaryCell(PdfPTable table, String label, String value, boolean highlight) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, font(8, Font.NORMAL, MUTED)));
        labelCell.setBackgroundColor(SOFT);
        labelCell.setBorderColor(BORDER);
        labelCell.setPadding(8);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value,
                font(highlight ? 11 : 9.5f, Font.BOLD, highlight ? PRIMARY : NAVY)));
        valueCell.setBorderColor(BORDER);
        valueCell.setPadding(8);
        table.addCell(valueCell);
    }

    /** Adds a KPI tile used on the student summary report. */
    private void addKpi(PdfPTable table, String label, String value, String hint, boolean positive) {
        Paragraph labelParagraph = new Paragraph(label.toUpperCase(), font(7.5f, Font.BOLD, MUTED));
        labelParagraph.setSpacingAfter(4);
        Paragraph valueParagraph = new Paragraph(value, font(17, Font.BOLD, positive ? NAVY : AMBER));
        valueParagraph.setSpacingAfter(2);
        Paragraph hintParagraph = new Paragraph(hint, font(8, Font.NORMAL, MUTED));
        PdfPCell cell = new PdfPCell();
        cell.addElement(labelParagraph);
        cell.addElement(valueParagraph);
        cell.addElement(hintParagraph);
        cell.setBackgroundColor(SOFT);
        cell.setBorderColor(BORDER);
        cell.setPadding(10);
        table.addCell(cell);
    }

    /** Adds the overall totals row beneath an attendance table. */
    private void addTotalRow(PdfPTable table, AttendanceService.Overall overall) {
        PdfPCell label = new PdfPCell(new Phrase("Overall attendance", font(8.5f, Font.BOLD, NAVY)));
        label.setColspan(3);
        label.setBackgroundColor(SOFT);
        label.setBorderColor(BORDER);
        label.setPadding(7);
        table.addCell(label);

        PdfPCell present = new PdfPCell(new Phrase(overall.attended() + " attended",
                font(8.5f, Font.NORMAL, MUTED)));
        present.setColspan(2);
        present.setBackgroundColor(SOFT);
        present.setBorderColor(BORDER);
        present.setPadding(7);
        table.addCell(present);

        PdfPCell percent = new PdfPCell(new Phrase(overall.percentageLabel(),
                font(9, Font.BOLD, overall.percentage() >= 75 ? GREEN : AMBER)));
        percent.setBackgroundColor(SOFT);
        percent.setBorderColor(BORDER);
        percent.setPadding(7);
        percent.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(percent);
    }

    /** Adds a styled table header cell. */
    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text.toUpperCase(), font(7.5f, Font.BOLD, Color.WHITE)));
        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(NAVY);
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.addCell(cell);
    }

    /** Adds a body cell with alignment and optional warning colour. */
    private void addCell(PdfPTable table, String text, int alignment, boolean warning) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text,
                font(8.8f, warning ? Font.BOLD : Font.NORMAL, warning ? AMBER : NAVY)));
        cell.setBorderColor(BORDER);
        cell.setPadding(6.5f);
        cell.setHorizontalAlignment(alignment);
        table.addCell(cell);
    }

    /** Creates a styled section heading paragraph. */
    private Paragraph sectionHeading(String text) {
        Paragraph paragraph = new Paragraph(text, font(11.5f, Font.BOLD, NAVY));
        paragraph.setSpacingBefore(4);
        paragraph.setSpacingAfter(2);
        return paragraph;
    }

    /** Creates an empty spacer paragraph of the given height. */
    private Paragraph spacer(float height) {
        Paragraph paragraph = new Paragraph(" ", font(height, Font.NORMAL, Color.WHITE));
        paragraph.setSpacingAfter(height);
        return paragraph;
    }

    /** Adds the confidentiality footer to the current page. */
    private void addFooter(Document document) throws IOException {
        try {
            Paragraph footer = new Paragraph(
                    "Generated by " + AppConfig.appName() + " on "
                            + LocalDateTime.now().format(DISPLAY_STAMP)
                            + "  ·  " + AppConfig.institution(),
                    font(7.8f, Font.NORMAL, MUTED));
            footer.setSpacingBefore(22);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);
        } catch (com.lowagie.text.DocumentException e) {
            throw new IOException("Could not write the report footer: " + e.getMessage(), e);
        }
    }

    /** Creates a font with size, style and colour. */
    private Font font(float size, int style, Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, size, style, color);
    }

    /** Formats a GPA value to two decimal places. */
    private String format(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }

    /** Builds a unique report filename inside the reports directory. */
    private Path reportPath(String prefix, Student student) {
        String base = student.matricNo() == null ? "student"
                : student.matricNo().replaceAll("[^A-Za-z0-9]+", "_");
        String filename = prefix + "_" + base + "_"
                + LocalDateTime.now().format(FILE_STAMP) + ".pdf";
        return AppConfig.reportsDirectory().resolve(filename);
    }
}
