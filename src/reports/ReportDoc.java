package reports;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfTemplate;
import org.openpdf.text.pdf.PdfWriter;

// The one place that knows how a MediCare+ PDF looks (A4, blue header band on every page,
// "Page x of y" footer, coloured table headers, zebra rows). The three reports only say WHAT to show.
final class ReportDoc {

    static final Color NAVY = new Color(0x1e, 0x3a, 0x8a);
    static final Color CORAL = new Color(0xff, 0x86, 0x7c);
    static final Color INK = new Color(0x0f, 0x17, 0x2a);
    static final Color GREY = new Color(0x64, 0x74, 0x8b);
    static final Color ZEBRA = new Color(0xf4, 0xf8, 0xfb);
    static final Color LINE = new Color(0xdb, 0xea, 0xfe);

    // The same theme colours as the portal screens
    static final Color BLUE = new Color(0x3a, 0x7b, 0xd5);
    static final Color PINK = new Color(0xf8, 0x57, 0xa6);
    static final Color PURPLE = new Color(0x73, 0x03, 0xc0);
    static final Color GREEN = new Color(0x47, 0x9f, 0x78);
    static final Color GOLD = new Color(0xf7, 0x97, 0x1e);

    private static final Color OK = new Color(0x16, 0xa3, 0x4a);
    private static final Color BAD = new Color(0xdc, 0x26, 0x26);
    private static final Color WAIT = new Color(0xd9, 0x77, 0x06);

    // The standard PDF fonts only know Western characters; anything else would print as an empty box.
    private static final CharsetEncoder LATIN = Charset.forName("windows-1252").newEncoder();

    private final Document document = new Document(PageSize.A4, 36, 36, 70, 52);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final PdfWriter writer;

    ReportDoc(String reportTitle) throws DocumentException {
        writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new Frame(reportTitle));
        document.addTitle(reportTitle);
        document.addAuthor("MediCare+");
        document.addCreator("MediCare+ Healthcare Management System");
        document.open();
    }

    // ---------- text helpers ----------
    static Font font(float size, int style, Color color) {
        return new Font(Font.HELVETICA, size, style, color);
    }

    // Makes any text safe for the PDF: no control characters, no characters the font cannot draw.
    static String safe(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') {
                b.append(' ');
            } else if (c < 32 || c == 127) {
                // skip control characters
            } else if (LATIN.canEncode(c)) {
                b.append(c);
            } else if (Character.isLowSurrogate(c)) {
                // second half of an emoji: already replaced
            } else {
                b.append('?');
            }
        }
        return b.toString();
    }

    private static Color statusColor(String s) {
        return switch (s) {
            case "Paid", "Completed" -> OK;
            case "Unpaid", "Cancelled" -> BAD;
            case "Pending" -> WAIT;
            default -> INK;
        };
    }

    // ---------- building blocks ----------
    void title(String main, String sub) throws DocumentException {
        Paragraph p = new Paragraph(safe(main), font(22, Font.BOLD, NAVY));
        p.setSpacingAfter(2);
        document.add(p);
        Paragraph s = new Paragraph(safe(sub), font(10, Font.NORMAL, GREY));
        s.setSpacingAfter(10);
        document.add(s);
    }

    void note(String text) throws DocumentException {
        Paragraph p = new Paragraph(safe(text), font(9, Font.ITALIC, GREY));
        p.setSpacingBefore(4);
        p.setSpacingAfter(4);
        document.add(p);
    }

    // Starts a new page when too little room is left for a heading plus a few rows.
    private void keepRoom() {
        if (writer.getVerticalPosition(true) - document.bottomMargin() < 120) {
            document.newPage();
        }
    }

    void section(String text, Color accent) throws DocumentException {
        keepRoom();
        Paragraph p = new Paragraph(safe(text), font(13, Font.BOLD, accent));
        p.setSpacingBefore(12);
        p.setSpacingAfter(6);
        document.add(p);
    }

    // A row of "label / big number" boxes.
    void stats(Color accent, String[][] labelValue) throws DocumentException {
        PdfPTable t = new PdfPTable(labelValue.length);
        t.setWidthPercentage(100);
        t.setSpacingAfter(6);
        for (String[] lv : labelValue) {
            PdfPCell c = new PdfPCell();
            c.setBorderColor(accent);
            c.setBorderWidth(1.2f);
            c.setPadding(7);
            c.setPaddingBottom(9);
            Paragraph l = new Paragraph(safe(lv[0]), font(8, Font.BOLD, GREY));
            Paragraph v = new Paragraph(safe(lv[1]), font(14, Font.BOLD, INK));
            v.setSpacingBefore(2);
            c.addElement(l);
            c.addElement(v);
            t.addCell(c);
        }
        document.add(t);
    }

    // Photo (or a coloured initial) on the left, label/value lines on the right.
    void profile(byte[] photo, String name, String[][] fields, Color accent) throws DocumentException {
        PdfPTable outer = new PdfPTable(new float[] {1.1f, 4f});
        outer.setWidthPercentage(100);
        outer.setSpacingAfter(6);

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.setPaddingRight(8);
        Image img = null;
        if (photo != null && photo.length > 0) {
            try {
                img = Image.getInstance(photo);
                img.scaleToFit(84, 84);
            } catch (Exception e) {
                img = null;                           // damaged picture: use the placeholder instead
            }
        }
        if (img != null) {
            left.addElement(img);
        } else {
            String initial = name == null || name.isBlank() ? "?" : safe(name.trim().substring(0, 1).toUpperCase());
            Paragraph ph = new Paragraph(initial, font(34, Font.BOLD, Color.WHITE));
            ph.setAlignment(Element.ALIGN_CENTER);
            PdfPCell box = new PdfPCell(ph);
            box.setBackgroundColor(accent);
            box.setBorder(Rectangle.NO_BORDER);
            box.setFixedHeight(84);
            box.setHorizontalAlignment(Element.ALIGN_CENTER);
            box.setVerticalAlignment(Element.ALIGN_MIDDLE);
            PdfPTable inner = new PdfPTable(1);
            inner.setTotalWidth(84);
            inner.setLockedWidth(true);
            inner.addCell(box);
            left.addElement(inner);
        }
        outer.addCell(left);

        PdfPTable details = new PdfPTable(new float[] {1.3f, 3f});
        details.setWidthPercentage(100);
        PdfPCell nameCell = new PdfPCell(new Phrase(safe(name), font(15, Font.BOLD, INK)));
        nameCell.setColspan(2);
        nameCell.setBorder(Rectangle.NO_BORDER);
        nameCell.setPaddingBottom(4);
        details.addCell(nameCell);
        for (String[] f : fields) {
            PdfPCell k = new PdfPCell(new Phrase(safe(f[0]), font(9, Font.BOLD, GREY)));
            k.setBorder(Rectangle.BOTTOM);
            k.setBorderColor(LINE);
            k.setPadding(3);
            String value = f[1] == null || f[1].isBlank() ? "-" : f[1];
            PdfPCell v = new PdfPCell(new Phrase(safe(value), font(9, Font.NORMAL, INK)));
            v.setBorder(Rectangle.BOTTOM);
            v.setBorderColor(LINE);
            v.setPadding(3);
            details.addCell(k);
            details.addCell(v);
        }
        PdfPCell right = new PdfPCell(details);
        right.setBorder(Rectangle.NO_BORDER);
        outer.addCell(right);
        document.add(outer);
    }

    // A table with a coloured header. rightCols = columns aligned right (money), statusCols = coloured text.
    // An empty list prints a friendly line instead of an empty table.
    void table(String[] heads, float[] widths, List<String[]> rows, Color accent,
               int[] rightCols, int[] statusCols, String emptyText) throws DocumentException {
        if (rows.isEmpty()) {
            note(emptyText);
            return;
        }
        PdfPTable t = new PdfPTable(widths.length);
        t.setWidthPercentage(100);
        t.setWidths(widths);
        t.setHeaderRows(1);
        t.setSpacingAfter(6);
        for (int i = 0; i < heads.length; i++) {
            PdfPCell c = new PdfPCell(new Phrase(safe(heads[i]), font(8.5f, Font.BOLD, Color.WHITE)));
            c.setBackgroundColor(accent);
            c.setBorder(Rectangle.NO_BORDER);
            c.setPadding(5);
            c.setHorizontalAlignment(contains(rightCols, i) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            t.addCell(c);
        }
        int n = 0;
        for (String[] row : rows) {
            for (int i = 0; i < widths.length; i++) {
                String text = i < row.length ? row[i] : "";
                Color color = contains(statusCols, i) ? statusColor(text) : INK;
                boolean totalRow = row.length > 0 && "TOTAL".equals(row[0]);
                int style = contains(statusCols, i) || totalRow ? Font.BOLD : Font.NORMAL;
                PdfPCell c = new PdfPCell(new Phrase(safe(text), font(8.5f, style, color)));
                c.setBorderColor(LINE);
                c.setBorderWidth(0.5f);
                c.setPadding(4);
                if (n % 2 == 1) {
                    c.setBackgroundColor(ZEBRA);
                }
                if (contains(rightCols, i)) {
                    c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                }
                t.addCell(c);
            }
            n++;
        }
        document.add(t);
    }

    private static boolean contains(int[] a, int v) {
        if (a == null) return false;
        for (int x : a) if (x == v) return true;
        return false;
    }

    byte[] finish() {
        document.close();
        return out.toByteArray();
    }

    // ---------- header band and footer on every page ----------
    private static final class Frame extends PdfPageEventHelper {
        private final String title;
        private PdfTemplate total;
        private BaseFont base;

        Frame(String title) {
            this.title = safe(title);
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            try {
                base = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            total = writer.getDirectContent().createTemplate(40, 12);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float w = document.getPageSize().getWidth();
            float h = document.getPageSize().getHeight();

            cb.saveState();
            cb.setColorFill(NAVY);
            cb.rectangle(0, h - 46, w, 46);
            cb.fill();
            cb.setColorFill(CORAL);
            cb.rectangle(0, h - 49, w, 3);
            cb.fill();
            cb.restoreState();

            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("MediCare+", font(17, Font.BOLD, Color.WHITE)), 36, h - 30, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase(title, font(11, Font.NORMAL, Color.WHITE)), w - 36, h - 29, 0);

            cb.saveState();
            cb.setColorStroke(LINE);
            cb.moveTo(36, 40);
            cb.lineTo(w - 36, 40);
            cb.stroke();
            cb.restoreState();

            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("Generated " + stamp + "  |  Confidential: contains personal health information",
                            font(7.5f, Font.NORMAL, GREY)), 36, 28, 0);
            String pageText = "Page " + writer.getPageNumber() + " of ";
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase(pageText, font(8, Font.NORMAL, GREY)), w - 36 - 17, 28, 0);
            cb.addTemplate(total, w - 36 - 13, 28);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            total.beginText();
            total.setFontAndSize(base, 8);
            total.setColorFill(GREY);
            total.setTextMatrix(0, 0);
            total.showText(String.valueOf(writer.getPageNumber() - 1));
            total.endText();
        }
    }
}
