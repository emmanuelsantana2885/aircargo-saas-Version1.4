package com.aircargo.auditreportsservice.infrastructure.web;

import com.aircargo.auditreportsservice.application.usecase.BiQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bi")
public class BiController {

    private final BiQueryService biUseCase;

    public BiController(BiQueryService biUseCase) {
        this.biUseCase = biUseCase;
    }

    @GetMapping("/flights")
    public ResponseEntity<List<Map<String, Object>>> getFlights(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getFlights(dateFrom, dateTo));
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<Map<String, Object>>> getBookings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getBookings(dateFrom, dateTo));
    }

    @GetMapping("/mawbs")
    public ResponseEntity<List<Map<String, Object>>> getMawbs() {
        return ResponseEntity.ok(biUseCase.getMawbs());
    }

    @GetMapping("/receipts")
    public ResponseEntity<List<Map<String, Object>>> getReceipts() {
        return ResponseEntity.ok(biUseCase.getReceipts());
    }

    @GetMapping("/ulds")
    public ResponseEntity<List<Map<String, Object>>> getUlds() {
        return ResponseEntity.ok(biUseCase.getUlds());
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(biUseCase.getDashboard());
    }

    @GetMapping("/daily")
    public ResponseEntity<List<Map<String, Object>>> getDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getDaily(dateFrom, dateTo));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getSummary(dateFrom, dateTo));
    }

    @GetMapping("/by-location")
    public ResponseEntity<List<Map<String, Object>>> getByLocation() {
        return ResponseEntity.ok(biUseCase.getByLocation());
    }

    @GetMapping("/timeline")
    public ResponseEntity<List<Map<String, Object>>> getTimeline(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getTimeline(dateFrom, dateTo));
    }

    @GetMapping("/top-mawbs")
    public ResponseEntity<List<Map<String, Object>>> getTopMawbs(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(biUseCase.getTopMawbs(limit));
    }

    @GetMapping("/flight-performance")
    public ResponseEntity<List<Map<String, Object>>> getFlightPerformance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ResponseEntity.ok(biUseCase.getFlightPerformance(dateFrom, dateTo));
    }
}
