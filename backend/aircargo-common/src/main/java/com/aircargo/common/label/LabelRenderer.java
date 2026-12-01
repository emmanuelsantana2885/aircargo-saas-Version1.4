package com.aircargo.common.label;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.Writer;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class LabelRenderer {

    private static final double MM_PER_INCH = 25.4;
    private static final double MM_PER_PT = 25.4 / 72.0;
    private static final int MAX_IMAGE_PX = 512;
    private static final String DEFAULT_FONT = "Helvetica, Arial, sans-serif";

    private final ObjectMapper objectMapper;

    public LabelRenderer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public static class LabelSpec {
        public double widthInches;
        public double heightInches;
        public String orientation = "HORIZONTAL";
        public int dpi = 203;
        public String configJson = "{\"elements\":[]}";
    }

    public static class Element {
        public String id;
        public String t = "text";
        public double x;
        public double y;
        public double w;
        public double h;
        public String name = "";
        public String field = "";
        public String txt = "";
        public String dataSource = "";
        public String listCol = "";
        public String formula = "";
        public String numKind = "";
        // Tipo de campo del editor: text | letters | digits | float | formula | date.
        // Discriminación de la entrada: letters/digits/float filtran el valor recibido
        // (base de datos, listado, formulario); formula evalúa una expresión matemática.
        public String ftype = "";
        public Integer decimals;
        public String dateFmt = "";
        public String dateAuto = "";
        public Integer counterStart;
        public Integer counterStep;
        public Integer counterPad;
        public double pt = 10;
        public String f = "sans";
        public boolean b;
        public boolean i;
        public boolean u;
        public boolean s;
        public String hl = "";
        public String hc = "";
        public boolean inv;
        public String al = "l";
        public String va = "t";
        public double lh = 1.2;
        public double ls = 0;
        public String fc = "#000000";
        // Modo de ajuste de texto: "wrap" (varias líneas), "fit" (reducir),
        // "grow" (crecer), "one" (una sola línea). Vacío/"one" = 1 línea (default).
        public String wr = "";
        public double th = 0.3;
        public double radius = 0;
        public String fill = "";
        public String src = "";
        public String barSource = "fixed";
        public String barField = "";
        public String barFormat = "CODE128";
        public double barcodeHeight = 15;

        public boolean bound() {
            if (dataSource != null && !dataSource.isBlank() && !"TEXT".equalsIgnoreCase(dataSource)) {
                return true;
            }
            return field != null && !field.isBlank() && !"false".equalsIgnoreCase(field);
        }

        public String bindingKey() {
            if (dataSource != null && !dataSource.isBlank() && !"TEXT".equalsIgnoreCase(dataSource)) {
                return dataSource;
            }
            if ("true".equalsIgnoreCase(field)) {
                return name;
            }
            return field;
        }

        public boolean highlighted() {
            return hl != null && !hl.isBlank() && !"false".equalsIgnoreCase(hl) && !"none".equalsIgnoreCase(hl);
        }
    }

    public List<Element> parseElements(String configJson) {
        List<Element> out = new ArrayList<>();
        if (configJson == null || configJson.isBlank()) {
            return out;
        }
        try {
            JsonNode root = objectMapper.readTree(configJson);
            JsonNode arr = root.has("elements") ? root.get("elements") : root;
            if (arr != null && arr.isArray()) {
                for (JsonNode node : arr) {
                    out.add(parseElement(node));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private Element parseElement(JsonNode node) {
        Element el = new Element();
        el.id = firstText(node, "", "id");
        if (el.id.isBlank()) {
            el.id = UUID.randomUUID().toString().substring(0, 8);
        }
        el.t = firstText(node, "text", "t", "type");
        String rawFormat = firstText(node, "", "barFormat", "barcodeFormat");
        String lower = el.t == null ? "" : el.t.toLowerCase();
        switch (lower) {
            case "qrcode", "qr", "barcode-qr" -> {
                el.t = "bar";
                el.barFormat = "QR";
            }
            case "barcode", "code128", "bc" -> el.t = "bar";
            case "rectangle" -> el.t = "rect";
            case "image", "img" -> el.t = "image";
            default -> el.t = lower.isBlank() ? "text" : lower;
        }
        if (!rawFormat.isBlank()) {
            el.barFormat = rawFormat;
        }
        el.x = firstDouble(node, 0, "x");
        el.y = firstDouble(node, 0, "y");
        el.w = firstDouble(node, 0, "w");
        el.h = firstDouble(node, 0, "h");
        el.name = firstText(node, "", "name");
        el.field = nodeField(node);
        el.txt = firstText(node, "", "txt", "text");
        el.dataSource = firstText(node, "", "dataSource");
        el.listCol = firstText(node, "", "listCol");
        el.formula = firstText(node, "", "formula");
        el.numKind = firstText(node, "", "numKind");
        el.ftype = firstText(node, "", "ftype").toLowerCase();
        el.decimals = node.has("decimals") && node.get("decimals").isNumber() ? node.get("decimals").asInt() : null;
        el.dateFmt = firstText(node, "", "dateFmt");
        el.dateAuto = firstText(node, "", "dateAuto");
        el.counterStart = node.has("counterStart") ? node.get("counterStart").asInt() : null;
        el.counterStep = node.has("counterStep") ? node.get("counterStep").asInt() : null;
        el.counterPad = node.has("counterPad") ? node.get("counterPad").asInt() : null;
        el.pt = firstDouble(node, 0, "pt");
        if (el.pt <= 0) {
            double legacy = firstDouble(node, 0, "fontSize");
            el.pt = legacy > 0 ? legacy / MM_PER_PT : 10;
        }
        el.f = firstText(node, "sans", "f", "font");
        el.b = flag(node, "b", "bold");
        el.i = flag(node, "i", "italic");
        el.u = flag(node, "u", "underline");
        el.s = flag(node, "s", "strike");
        el.hl = nodeText(node, "hl");
        el.hc = firstText(node, "", "hc", "highlightColor");
        el.inv = flag(node, "inv", "invert");
        el.al = normalizeAlign(firstText(node, "", "al", "align"));
        el.va = normalizeValign(firstText(node, "", "va", "valign"));
        el.lh = firstDouble(node, 1.2, "lh");
        el.ls = firstDouble(node, 0, "ls");
        el.fc = firstText(node, "#000000", "fc", "color");
        // "wr" admite el modo string del editor (wrap/fit/grow/one) y el
        // booleano legacy de plantillas antiguas (true = wrap, false = una línea).
        JsonNode wrNode = node.get("wr");
        if (wrNode != null && !wrNode.isNull()) {
            el.wr = wrNode.isBoolean() ? (wrNode.asBoolean() ? "wrap" : "") : wrNode.asText("").trim();
        }
        el.th = firstDouble(node, 0.3, "th", "stroke");
        el.radius = firstDouble(node, 0, "radius");
        el.fill = firstText(node, "", "fill");
        el.src = firstText(node, "", "src", "image");
        el.barSource = firstText(node, "fixed", "barSource");
        el.barField = firstText(node, "", "barField");
        el.barcodeHeight = firstDouble(node, 15, "barcodeHeight");
        if (el.h > 0 && el.t.equals("bar") && !node.has("barcodeHeight")) {
            el.barcodeHeight = el.h;
        }
        return el;
    }

    public String renderZpl(LabelSpec spec, List<Map<String, String>> dataList, int quantity) {
        double labelW = spec.widthInches;
        double labelH = spec.heightInches;
        if ("VERTICAL".equalsIgnoreCase(spec.orientation)) {
            double tmp = labelW;
            labelW = labelH;
            labelH = tmp;
        }
        int dpi = spec.dpi > 0 ? spec.dpi : 203;
        int pw = mmToDots(labelW * MM_PER_INCH, dpi);
        int ll = mmToDots(labelH * MM_PER_INCH, dpi);
        List<Element> elements = parseElements(spec.configJson);
        List<Map<String, String>> records = normalizeRecords(dataList);
        int q = Math.max(1, quantity);

        StringBuilder sb = new StringBuilder();
        for (Map<String, String> data : records) {
            for (int copy = 0; copy < q; copy++) {
                sb.append("^XA")
                        .append("^PW").append(pw)
                        .append("^LL").append(ll)
                        .append("^CI28")
                        .append("^BY2,2.0");
                for (Element el : elements) {
                    renderElementZpl(sb, el, data, dpi, pw);
                }
                sb.append("^XZ\n");
            }
        }
        return sb.toString();
    }

    public byte[] renderPdf(LabelSpec spec, List<Map<String, String>> dataList, int quantity) throws IOException {
        double labelW = spec.widthInches;
        double labelH = spec.heightInches;
        if ("VERTICAL".equalsIgnoreCase(spec.orientation)) {
            double tmp = labelW;
            labelW = labelH;
            labelH = tmp;
        }
        List<Element> elements = parseElements(spec.configJson);
        List<Map<String, String>> records = normalizeRecords(dataList);
        int q = Math.max(1, quantity);
        String html = buildPdfHtml(labelW, labelH, elements, records, q);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            var builder = new com.openhtmltopdf.pdfboxout.PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IOException("PDF render failed", e);
        }
    }

    private void renderElementZpl(StringBuilder sb, Element el, Map<String, String> data, int dpi, int pageWidthDots) {
        int x = mmToDots(el.x, dpi);
        int y = mmToDots(el.y, dpi);
        switch (el.t) {
            case "bar" -> renderBarZpl(sb, el, data, dpi, x, y);
            case "line", "rect", "ellipse" -> renderShapeZpl(sb, el, dpi, x, y);
            case "image" -> renderImageZpl(sb, el, dpi, x, y);
            default -> renderTextZpl(sb, el, data, dpi, x, y, pageWidthDots);
        }
    }

    private void renderTextZpl(StringBuilder sb, Element el, Map<String, String> data,
                               int dpi, int x, int y, int pageWidthDots) {
        String value = resolveText(el, data);
        int fh = Math.max(1, (int) Math.round(el.pt * dpi / 72.0));
        int fw = Math.max(1, (int) Math.round(fh * 0.55));
        int bw = el.w > 0 ? mmToDots(el.w, dpi) : Math.max(1, pageWidthDots - x);
        int lines = (el.wr == null || el.wr.isBlank() || "one".equals(el.wr)) ? 1 : 6;
        int align = switch (el.al) {
            case "c" -> 1;
            case "r" -> 2;
            default -> 0;
        };
        sb.append("^FO").append(x).append(',').append(y)
                .append("^A0N,").append(fh).append(',').append(fw)
                .append("^FB").append(bw).append(',').append(lines).append(",0,").append(align);
        if (el.inv || el.highlighted()) {
            sb.append("^FR");
        }
        sb.append("^FD").append(zplEscape(value)).append("^FS");
    }

    private void renderBarZpl(StringBuilder sb, Element el, Map<String, String> data,
                              int dpi, int x, int y) {
        String value = resolveBar(el, data);
        int heightDots = Math.max(1, mmToDots(el.barcodeHeight > 0 ? el.barcodeHeight : el.h, dpi));
        boolean qr = "QR".equalsIgnoreCase(el.barFormat) || "QRCODE".equalsIgnoreCase(el.barFormat);
        if (qr) {
            double sideMm = el.w > 0 ? Math.min(el.w, el.h > 0 ? el.h : el.w) : 20;
            int mag = Math.max(1, Math.min(10, (int) Math.round(mmToDots(sideMm, dpi) / 32.0)));
            sb.append("^FO").append(x).append(',').append(y)
                    .append("^BQN,2,").append(mag)
                    .append("^FDQA,").append(zplEscape(value)).append("^FS");
        } else {
            sb.append("^FO").append(x).append(',').append(y)
                    .append("^BCN,").append(heightDots).append(",Y,N,N")
                    .append("^FD").append(zplEscape(value)).append("^FS");
        }
    }

    private void renderShapeZpl(StringBuilder sb, Element el, int dpi, int x, int y) {
        int w = Math.max(1, mmToDots(el.w, dpi));
        int h = Math.max(1, mmToDots(el.h, dpi));
        double thicknessMm = el.th > 0 ? el.th : Math.min(w, h) / 2.0;
        int thickness = Math.max(1, mmToDots(thicknessMm, dpi));
        if ("line".equals(el.t)) {
            if (el.w >= el.h) {
                int oy = y + Math.max(0, (h - thickness) / 2);
                sb.append("^FO").append(x).append(',').append(oy)
                        .append("^GB").append(w).append(',').append(thickness).append(',').append(thickness).append(",B,0^FS");
            } else {
                int ox = x + Math.max(0, (w - thickness) / 2);
                sb.append("^FO").append(ox).append(',').append(y)
                        .append("^GB").append(thickness).append(',').append(h).append(',').append(thickness).append(",B,0^FS");
            }
        } else if ("ellipse".equals(el.t)) {
            sb.append("^FO").append(x).append(',').append(y)
                    .append("^GE").append(w).append(',').append(h).append(',').append(thickness).append(",B^FS");
        } else {
            int rounding = (int) Math.max(0, Math.min(8, Math.round(el.radius / 0.4)));
            sb.append("^FO").append(x).append(',').append(y)
                    .append("^GB").append(w).append(',').append(h).append(',').append(thickness).append(",B,").append(rounding).append("^FS");
        }
    }

    private void renderImageZpl(StringBuilder sb, Element el, int dpi, int x, int y) {
        BufferedImage img = decodeImage(el.src);
        if (img == null) {
            return;
        }
        BufferedImage mono = toMonochrome(img);
        int width = mono.getWidth();
        int height = mono.getHeight();
        int bytesPerRow = (width + 7) / 8;
        byte[] packed = new byte[bytesPerRow * height];
        for (int yy = 0; yy < height; yy++) {
            for (int xx = 0; xx < width; xx++) {
                int rgb = mono.getRGB(xx, yy);
                int lum = ((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF);
                if (lum < 384) {
                    int idx = yy * bytesPerRow + (xx >> 3);
                    packed[idx] |= (byte) (0x80 >> (xx & 7));
                }
            }
        }
        sb.append("^FO").append(x).append(',').append(y)
                .append("^GFA,").append(packed.length).append(',').append(packed.length).append(',').append(bytesPerRow).append(',')
                .append(hex(packed)).append("^FS");
    }

    private String buildPdfHtml(double labelW, double labelH, List<Element> elements,
                                List<Map<String, String>> records, int quantity) {
        String widthMm = round2(labelW * MM_PER_INCH);
        String heightMm = round2(labelH * MM_PER_INCH);
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset='UTF-8'/><style>")
                .append("html,body{margin:0;padding:0;}")
                .append("body{font-family:").append(DEFAULT_FONT).append(";}")
                .append("@page{size:").append(widthMm).append("mm ").append(heightMm).append("mm;margin:0}")
                .append(".label{position:relative;width:").append(widthMm).append("mm;height:").append(heightMm)
                .append("mm;overflow:hidden;box-sizing:border-box;page-break-after:always;}")
                .append("</style></head><body>");
        boolean first = true;
        for (Map<String, String> data : records) {
            for (int copy = 0; copy < quantity; copy++) {
                sb.append(first ? "<div class='label' style='page-break-after:always'>" : "<div class='label'>");
                first = false;
                for (Element el : elements) {
                    sb.append(renderElementHtml(el, data, labelW * MM_PER_INCH, labelH * MM_PER_INCH));
                }
                sb.append("</div>");
            }
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    private String renderElementHtml(Element el, Map<String, String> data, double pageWmm, double pageHmm) {
        double width = el.w > 0 ? el.w : Math.max(1, pageWmm - el.x);
        double height = el.h > 0 ? el.h : 0;
        String box = "position:absolute;left:" + round2(el.x) + "mm;top:" + round2(el.y) + "mm;width:"
                + round2(width) + "mm;" + (height > 0 ? "height:" + round2(height) + "mm;" : "");
        switch (el.t) {
            case "bar" -> {
                return renderBarHtml(el, data, pageWmm);
            }
            case "image" -> {
                if (el.src == null || el.src.isBlank()) {
                    return "";
                }
                String h = height > 0 ? "height:" + round2(height) + "mm;" : "";
                return "<img style='" + box + h + "object-fit:contain;' src=\"" + htmlAttr(el.src) + "\"/>";
            }
            case "line" -> {
                String color = safeColor(el.fc);
                double thickness = el.th > 0 ? el.th : Math.min(width, Math.max(height, 0.2));
                if (width >= height) {
                    String top = round2(el.y + Math.max(0, (height - thickness) / 2.0));
                    return "<div style='position:absolute;left:" + round2(el.x) + "mm;top:" + top + "mm;width:"
                            + round2(width) + "mm;height:" + round2(thickness) + "mm;background:" + color + ";'></div>";
                }
                String left = round2(el.x + Math.max(0, (width - thickness) / 2.0));
                return "<div style='position:absolute;left:" + left + "mm;top:" + round2(el.y) + "mm;width:"
                        + round2(thickness) + "mm;height:" + round2(Math.max(height, 0.2)) + "mm;background:" + color + ";'></div>";
            }
            case "rect", "ellipse" -> {
                String color = safeColor(el.fc);
                String borderStyle = lineStyle(el.ls);
                String radius = "ellipse".equals(el.t) ? "50%" : round2(el.radius) + "mm";
                String bg = el.fill != null && !el.fill.isBlank() ? "background:" + safeColor(el.fill) + ";" : "";
                return "<div style='" + box + "border:" + round2(Math.max(0.1, el.th)) + "mm " + borderStyle + " " + color
                        + ";border-radius:" + radius + ";" + bg + "'></div>";
            }
            default -> {
                return renderTextHtml(el, data, box, height);
            }
        }
    }

    private String renderTextHtml(Element el, Map<String, String> data, String box, double height) {
        String value = resolveText(el, data);
        String font = pdfFont(el.f);
        String weight = el.b ? "bold" : "normal";
        String style = el.i ? "italic" : "normal";
        StringBuilder decoration = new StringBuilder();
        if (el.u) {
            decoration.append("underline ");
        }
        if (el.s) {
            decoration.append("line-through");
        }
        String color = safeColor(el.fc);
        String bg = "";
        if (el.inv) {
            color = "#FFFFFF";
            bg = "background:#000000;";
        } else if (el.highlighted()) {
            bg = "background:" + safeColor(el.hc != null && !el.hc.isBlank() ? el.hc : "#FFFF00") + ";";
        }
        String align = switch (el.al) {
            case "c" -> "center";
            case "r" -> "right";
            case "j" -> "justify";
            default -> "left";
        };
        String valign = switch (el.va) {
            case "m" -> "middle";
            case "b" -> "bottom";
            default -> "top";
        };
        String whiteSpace = (el.wr != null && !el.wr.isBlank() && !"one".equals(el.wr)) ? "pre-wrap;word-wrap:break-word;" : "pre;";
        String boxHeight = height > 0 ? "height:" + round2(height) + "mm;" : "";
        return "<div style='" + box + boxHeight + "display:table;" + bg + "'>"
                + "<div style='display:table-cell;vertical-align:" + valign + ";width:" + round2(el.w > 0 ? el.w : 100) + "mm;"
                + "font-family:" + font + ";font-size:" + round2(el.pt) + "pt;font-weight:" + weight + ";font-style:" + style + ";"
                + "text-decoration:" + decoration.toString().trim() + ";color:" + color + ";"
                + "text-align:" + align + ";line-height:" + round2(el.lh) + ";letter-spacing:" + round2(el.ls) + "mm;"
                + "white-space:" + whiteSpace + "'>" + htmlEscape(value) + "</div></div>";
    }

    private String renderBarHtml(Element el, Map<String, String> data, double pageWmm) {
        String value = resolveBar(el, data);
        double width = el.w > 0 ? el.w : Math.max(1, pageWmm - el.x);
        double height = el.barcodeHeight > 0 ? el.barcodeHeight : (el.h > 0 ? el.h : 15);
        boolean qr = "QR".equalsIgnoreCase(el.barFormat) || "QRCODE".equalsIgnoreCase(el.barFormat);
        try {
            int pxW = Math.max(60, (int) Math.round(width * 10));
            int pxH = Math.max(40, (int) Math.round(height * 10));
            if (qr) {
                int side = Math.max(pxW, pxH);
                pxW = side;
                pxH = side;
            }
            byte[] png = renderBarcodePng(value, qr ? "QR" : "CODE128", pxW, pxH);
            String b64 = Base64.getEncoder().encodeToString(png);
            return "<img style='position:absolute;left:" + round2(el.x) + "mm;top:" + round2(el.y)
                    + "mm;width:" + round2(width) + "mm;height:" + round2(height) + "mm;' src=\"data:image/png;base64,"
                    + b64 + "\"/>";
        } catch (Exception e) {
            return "";
        }
    }

    private byte[] renderBarcodePng(String data, String format, int widthPx, int heightPx) throws Exception {
        String value = data == null || data.isBlank() ? "EMPTY" : data;
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.MARGIN, 0);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

        BufferedImage out;
        if ("QR".equals(format)) {
            Writer writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(value, BarcodeFormat.QR_CODE, widthPx, heightPx, hints);
            out = toImage(matrix, widthPx, heightPx);
        } else {
            Writer writer = new Code128Writer();
            BitMatrix matrix = writer.encode(value, BarcodeFormat.CODE_128, 0, 0, hints);
            BufferedImage moduleImg = toImage(matrix, matrix.getWidth(), matrix.getHeight());
            out = new BufferedImage(widthPx, heightPx, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, widthPx, heightPx);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(moduleImg, 0, 0, widthPx, heightPx, null);
            g.dispose();
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(out, "png", baos);
            return baos.toByteArray();
        }
    }

    private static BufferedImage toImage(BitMatrix matrix, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                img.setRGB(x, y, matrix.get(x, y) ? 0 : 0xFFFFFF);
            }
        }
        return img;
    }

    private BufferedImage decodeImage(String src) {
        if (src == null || src.isBlank()) {
            return null;
        }
        try {
            String base64;
            if (src.startsWith("data:")) {
                int comma = src.indexOf(',');
                if (comma < 0) {
                    return null;
                }
                base64 = src.substring(comma + 1);
            } else {
                base64 = src;
            }
            byte[] bytes = Base64.getDecoder().decode(base64);
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            return img == null ? null : scaleDown(img);
        } catch (Exception e) {
            return null;
        }
    }

    private static BufferedImage scaleDown(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        if (w <= MAX_IMAGE_PX) {
            return img;
        }
        int newW = MAX_IMAGE_PX;
        int newH = Math.max(1, (int) Math.round(h * (double) MAX_IMAGE_PX / w));
        BufferedImage scaled = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, newW, newH);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, newW, newH, null);
        g.dispose();
        return scaled;
    }

    private static BufferedImage toMonochrome(BufferedImage img) {
        return img;
    }

    private String resolveText(Element el, Map<String, String> data) {
        // Campo fecha automático (automizado por fórmula): hoy / ahora con formato.
        if (el.bound() && ("today".equals(el.dateAuto) || "now".equals(el.dateAuto))) {
            return formatDateNow(el.dateFmt);
        }
        // Campo fórmula matemática sobre los datos (p. ej. {GROSS_LBS} * 0.5 + 10).
        if (el.bound() && "formula".equals(el.ftype)
                && el.formula != null && !el.formula.isBlank()) {
            return evalFormula(el.formula, data);
        }
        String value = el.txt == null ? "" : el.txt;
        if (el.bound()) {
            String key = el.bindingKey();
            if (data != null && key != null && data.containsKey(key)) {
                String dv = data.get(key);
                if (dv != null) {
                    value = dv;
                }
            }
        }
        value = substitute(value, data);
        // Discriminación del valor recibido (base de datos / listado / formulario)
        if (el.bound()) {
            switch (el.ftype) {
                case "letters" -> value = value.replaceAll("[^\\p{L} ]", "");
                case "digits" -> value = value.replaceAll("[^0-9]", "");
                case "float" -> value = filterFloat(value);
                default -> { }
            }
        }
        return value;
    }

    // Flotante: dígitos + un solo punto decimal (+ signo inicial opcional)
    private static String filterFloat(String v) {
        if (v == null || v.isEmpty()) {
            return v == null ? "" : v;
        }
        StringBuilder out = new StringBuilder();
        boolean dot = false;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (Character.isDigit(c)) {
                out.append(c);
            } else if (c == '.' && !dot) {
                out.append(c);
                dot = true;
            } else if (c == '-' && out.length() == 0) {
                out.append(c);
            }
        }
        return out.toString();
    }

    // Fórmula matemática: sustituye {CAMPO}/[CAMPO] por valores numéricos y evalúa
    // (+ - * / y paréntesis). Ante cualquier error devuelve "" (nunca rompe la etiqueta).
    private static String evalFormula(String expr, Map<String, String> data) {
        try {
            String s = expr;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\\{\\{([^}]+)\\}\\}|\\{([^}]+)\\}|\\[([^\\]]+)\\]")
                    .matcher(s);
            StringBuffer sb = new StringBuffer();
            while (m.find()) {
                String key = (m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3)).trim();
                String v = (data == null) ? null : data.get(key);
                if (v == null) {
                    return "";
                }
                try {
                    m.appendReplacement(sb,
                            java.util.regex.Matcher.quoteReplacement(
                                    Double.toString(Double.parseDouble(v.trim().replace(',', '.')))));
                } catch (NumberFormatException e) {
                    return "";
                }
            }
            m.appendTail(sb);
            s = sb.toString();
            if (!s.matches("[\\d\\s+\\-*/().]+")) {
                return "";
            }
            double r = new Expr(s).parse();
            if (!Double.isFinite(r)) {
                return "";
            }
            return BigDecimal.valueOf(r).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        } catch (Exception e) {
            return "";
        }
    }

    // Parser descendente mínimo: expr -> term -> factor (números, paréntesis, menos unario)
    private static final class Expr {
        private final String s;
        private int i;

        Expr(String s) { this.s = s; }

        double parse() {
            double v = expr();
            ws();
            if (i != s.length()) {
                throw new IllegalArgumentException("trailing");
            }
            return v;
        }

        private double expr() {
            double v = term();
            while (true) {
                ws();
                if (peek('+')) { i++; v += term(); }
                else if (peek('-')) { i++; v -= term(); }
                else return v;
            }
        }

        private double term() {
            double v = factor();
            while (true) {
                ws();
                if (peek('*')) { i++; v *= factor(); }
                else if (peek('/')) { i++; v /= factor(); }
                else return v;
            }
        }

        private double factor() {
            ws();
            if (peek('(')) {
                i++;
                double v = expr();
                ws();
                if (!peek(')')) throw new IllegalArgumentException("paren");
                i++;
                return v;
            }
            if (peek('-')) { i++; return -factor(); }
            if (peek('+')) { i++; return factor(); }
            int start = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            if (start == i) throw new IllegalArgumentException("num");
            return Double.parseDouble(s.substring(start, i));
        }

        private boolean peek(char c) { return i < s.length() && s.charAt(i) == c; }
        private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
    }

    private String resolveBar(Element el, Map<String, String> data) {
        String value = el.txt == null ? "" : el.txt;
        if ("field".equalsIgnoreCase(el.barSource) && el.barField != null && !el.barField.isBlank()) {
            if (data != null && data.containsKey(el.barField)) {
                value = data.get(el.barField);
            }
        } else if (el.bound()) {
            String key = el.bindingKey();
            if (data != null && key != null && data.containsKey(key)) {
                value = data.get(key);
            }
        }
        return substitute(value, data);
    }

    private String substitute(String value, Map<String, String> data) {
        if (value == null || value.isEmpty() || data == null || data.isEmpty()) {
            return value == null ? "" : value;
        }
        String out = value;
        for (Map.Entry<String, String> e : data.entrySet()) {
            if (e.getKey() == null) {
                continue;
            }
            String token = "{{" + e.getKey() + "}}";
            if (out.contains(token)) {
                out = out.replace(token, e.getValue() == null ? "" : e.getValue());
            }
            token = "{" + e.getKey() + "}";
            if (out.contains(token)) {
                out = out.replace(token, e.getValue() == null ? "" : e.getValue());
            }
        }
        return out;
    }

    private static List<Map<String, String>> normalizeRecords(List<Map<String, String>> dataList) {
        List<Map<String, String>> records = new ArrayList<>();
        if (dataList != null) {
            for (Map<String, String> row : dataList) {
                records.add(row == null ? new HashMap<>() : row);
            }
        }
        if (records.isEmpty()) {
            records.add(new HashMap<>());
        }
        return records;
    }

    private static String pdfFont(String f) {
        if (f == null) {
            return DEFAULT_FONT;
        }
        // NOTA: comillas DOBLES, nunca simples — el HTML del PDF usa
        // atributos style='...' con comillas simples y openhtmltopdf parsea
        // XHTML estricto; una comilla simple dentro rompe el parseo (500).
        return switch (f.toLowerCase()) {
            case "mono", "consolas", "lucon", "jb", "fira", "hack", "cask", "meslo" -> "\"Courier New\", monospace";
            case "cond" -> "\"Arial Narrow\", \"Liberation Sans Narrow\", sans-serif";
            case "impact" -> "Impact, \"Arial Black\", sans-serif";
            case "arialblack" -> "\"Arial Black\", Arial, sans-serif";
            case "times", "georgia", "cambria" -> "\"Times New Roman\", serif";
            case "verdana" -> "Verdana, Geneva, sans-serif";
            case "tahoma" -> "Tahoma, Geneva, sans-serif";
            case "trebuchet" -> "\"Trebuchet MS\", sans-serif";
            case "segoe" -> "\"Segoe UI\", sans-serif";
            case "calibri" -> "Calibri, sans-serif";
            case "lucida" -> "\"Lucida Console\", monospace";
            default -> DEFAULT_FONT;
        };
    }

    private static String lineStyle(double ls) {
        if (ls <= 0) {
            return "solid";
        }
        int style = (int) Math.round(ls);
        return switch (style) {
            case 1 -> "dashed";
            case 2 -> "dotted";
            case 3 -> "double";
            default -> "solid";
        };
    }

    private static String safeColor(String color) {
        if (color == null || color.isBlank()) {
            return "#000000";
        }
        String c = color.trim();
        if (c.matches("#[0-9a-fA-F]{3,8}") || c.matches("(?i)(rgb|rgba|hsl|hsla)\\([0-9.,%\\s]+\\)")
                || c.matches("[a-zA-Z]+")) {
            return c;
        }
        return "#000000";
    }

    private static String normalizeAlign(String value) {
        if (value == null) {
            return "l";
        }
        return switch (value.toLowerCase()) {
            case "center", "centre", "c" -> "c";
            case "right", "r" -> "r";
            case "justify", "j" -> "j";
            default -> "l";
        };
    }

    private static String normalizeValign(String value) {
        if (value == null) {
            return "t";
        }
        return switch (value.toLowerCase()) {
            case "middle", "center", "centre", "m" -> "m";
            case "bottom", "b" -> "b";
            default -> "t";
        };
    }

    private static String nodeField(JsonNode node) {
        JsonNode v = node.get("field");
        if (v == null || v.isNull()) {
            return "";
        }
        if (v.isBoolean()) {
            return v.asBoolean() ? "true" : "";
        }
        return v.asText("");
    }

    private static String nodeText(JsonNode node, String name) {
        JsonNode v = node.get(name);
        if (v == null || v.isNull()) {
            return "";
        }
        if (v.isBoolean()) {
            return v.asBoolean() ? "true" : "";
        }
        return v.asText("");
    }

    private static boolean flag(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode v = node.get(name);
            if (v == null || v.isNull()) {
                continue;
            }
            if (v.isBoolean()) {
                if (v.asBoolean()) {
                    return true;
                }
            } else {
                String s = v.asText("");
                if ("true".equalsIgnoreCase(s) || "1".equals(s)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String firstText(JsonNode node, String fallback, String... names) {
        for (String name : names) {
            JsonNode v = node.get(name);
            if (v != null && !v.isNull() && !v.isContainerNode()) {
                String s = v.asText("");
                if (!s.isBlank()) {
                    return s;
                }
            }
        }
        return fallback;
    }

    private static double firstDouble(JsonNode node, double fallback, String... names) {
        for (String name : names) {
            JsonNode v = node.get(name);
            if (v != null && !v.isNull()) {
                if (v.isNumber()) {
                    return v.asDouble();
                }
                try {
                    String s = v.asText("").replace(',', '.').trim();
                    if (!s.isEmpty()) {
                        return Double.parseDouble(s);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return fallback;
    }

    private static int mmToDots(double mm, int dpi) {
        return Math.max(0, (int) Math.round(mm / MM_PER_INCH * dpi));
    }

    private static String round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static String zplEscape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("_", "_5F").replace("^", "_5E").replace("~", "_7E");
    }

    private static String htmlEscape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String htmlAttr(String s) {
        return htmlEscape(s).replace("\n", "").replace("\r", "");
    }

    // Formatos del editor de etiquetas (el editor conserva el texto exacto en dateFmt)
    private static String formatDateNow(String fmt) {
        String pattern = switch (fmt == null ? "" : fmt) {
            case "DD/MM/YYYY" -> "dd/MM/yyyy";
            case "DD-MM-YYYY" -> "dd-MM-yyyy";
            case "YYYY-MM-DD" -> "yyyy-MM-dd";
            case "MM/DD/YYYY" -> "MM/dd/yyyy";
            case "DD/MM/YY" -> "dd/MM/yy";
            case "YYYYMMDD" -> "yyyyMMdd";
            case "DD MMM YYYY" -> "dd MMM yyyy";
            case "DD-MM-YYYY HH:mm" -> "dd-MM-yyyy HH:mm";
            case "YYYY-MM-DD HH:mm" -> "yyyy-MM-dd HH:mm";
            default -> "dd - MM - yyyy";
        };
        return java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.ENGLISH));
    }

    private static String hex(byte[] data) {
        char[] digits = "0123456789ABCDEF".toCharArray();
        char[] out = new char[data.length * 2];
        for (int i = 0; i < data.length; i++) {
            int b = data[i] & 0xFF;
            out[i * 2] = digits[b >>> 4];
            out[i * 2 + 1] = digits[b & 0x0F];
        }
        return new String(out);
    }
}
