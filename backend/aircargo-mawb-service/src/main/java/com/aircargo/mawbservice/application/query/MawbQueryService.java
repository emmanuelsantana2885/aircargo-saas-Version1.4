package com.aircargo.mawbservice.application.query;

import com.aircargo.common.dto.PageResponse;
import com.aircargo.mawbservice.application.dto.MawbDTO;
import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import com.aircargo.mawbservice.domain.repository.MawbRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lado QUERY del servicio de MAWBs (paso 2 CQRS): solo lecturas, cacheadas y
 * sin estado ni efectos. Nunca muta ni publica eventos.
 */
public class MawbQueryService {

    private final MawbRepository mawbRepository;
    private final ObjectMapper objectMapper;

    public MawbQueryService(MawbRepository mawbRepository, ObjectMapper objectMapper) {
        this.mawbRepository = mawbRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<MawbDTO> getAll(UUID airlineId, UUID flightId, MawbStatus status) {
        List<Mawb> results;
        if (airlineId != null) {
            results = flightId != null
                    ? (status != null
                        ? mawbRepository.findByAirlineIdAndFlightIdAndStatus(airlineId, flightId, status)
                        : mawbRepository.findByAirlineIdAndFlightId(airlineId, flightId))
                    : (status != null
                        ? mawbRepository.findByAirlineIdAndStatus(airlineId, status)
                        : mawbRepository.findByAirlineId(airlineId));
        } else if (flightId != null) {
            results = status != null
                    ? mawbRepository.findByFlightIdAndStatus(flightId, status)
                    : mawbRepository.findByFlightId(flightId);
        } else {
            results = status != null
                    ? mawbRepository.findByStatus(status)
                    : mawbRepository.findAll();
        }
        return results.stream().map(MawbDTO::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<MawbDTO> getAll(UUID airlineId, UUID flightId, MawbStatus status, int page, int size) {
        PageRequest pageReq = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Mawb> results;
        if (airlineId != null) {
            results = flightId != null
                    ? (status != null
                        ? mawbRepository.findByAirlineIdAndFlightIdAndStatus(airlineId, flightId, status, pageReq)
                        : mawbRepository.findByAirlineIdAndFlightId(airlineId, flightId, pageReq))
                    : (status != null
                        ? mawbRepository.findByAirlineIdAndStatus(airlineId, status, pageReq)
                        : mawbRepository.findByAirlineId(airlineId, pageReq));
        } else if (flightId != null) {
            results = status != null
                    ? mawbRepository.findByFlightIdAndStatus(flightId, status, pageReq)
                    : mawbRepository.findByFlightId(flightId, pageReq);
        } else {
            results = status != null
                    ? mawbRepository.findByStatus(status, pageReq)
                    : mawbRepository.findAll(pageReq);
        }
        List<MawbDTO> dtoList = results.getContent().stream()
                .map(MawbDTO::fromEntity).collect(Collectors.toList());
        return PageResponse.of(dtoList, page, size, results.getTotalElements());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "mawbs", key = "#id")
    public Optional<MawbDTO> getById(UUID id) {
        return mawbRepository.findById(id).map(MawbDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Optional<MawbDTO> getByAwbNumber(String awbNumber) {
        return mawbRepository.findByAwbNumber(awbNumber).map(MawbDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<MawbDTO> getByFlightId(UUID flightId) {
        return mawbRepository.findByFlightId(flightId).stream()
                .map(MawbDTO::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public byte[] getSupportingDocsPdf(UUID id) {
        Optional<Mawb> opt = mawbRepository.findById(id);
        if (opt.isEmpty()) return null;
        Mawb mawb = opt.get();
        try {
            String html = buildSupportingDocsHtml(mawb);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            var builder = new com.openhtmltopdf.pdfboxout.PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private String buildSupportingDocsHtml(Mawb mawb) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><meta charset='UTF-8'/><style>")
          .append("body{font-family:sans-serif;padding:20px}")
          .append("h1{font-size:16px;margin-bottom:10px}")
          .append("table{width:100%;border-collapse:collapse}")
          .append("td,th{border:1px solid #333;padding:6px;font-size:12px}")
          .append("img{max-width:200px;max-height:200px}")
          .append("</style></head><body>")
          .append("<h1>MAWB: ").append(xmlEscape(mawb.getAwbNumber())).append("</h1>")
          .append("<p>Shipper: ").append(xmlEscape(mawb.getShipperName())).append("</p>")
          .append("<p>Consignee: ").append(xmlEscape(mawb.getConsigneeName())).append("</p>");

        String docs = mawb.getSupportingDocs();
        if (docs != null && !docs.isEmpty() && !"[]".equals(docs)) {
            sb.append("<h2>Supporting Documents</h2><table><tr><th>File</th><th>Preview</th></tr>");
            try {
                var list = objectMapper.readValue(docs, List.class);
                for (Object item : list) {
                    if (item instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> map = (Map<String, Object>) item;
                        String name = map.getOrDefault("name", "").toString();
                        String data = map.getOrDefault("data", "").toString();
                        sb.append("<tr><td>").append(xmlEscape(name)).append("</td>");
                        if (data != null && !data.isEmpty()) {
                            sb.append("<td><img src=\"").append(xmlEscape(data)).append("\"/></td>");
                        } else {
                            sb.append("<td>No preview</td>");
                        }
                        sb.append("</tr>");
                    }
                }
            } catch (Exception ignored) {}
            sb.append("</table>");
        }

        sb.append("</body></html>");
        return sb.toString();
    }

    private static String xmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}