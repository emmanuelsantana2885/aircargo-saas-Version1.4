package com.aircargo.mawbservice.domain.model;

import java.util.UUID;

public class Flight {

    private UUID id;
    private String flightNumber;

    public Flight() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getFlightNumber() { return flightNumber; }
    public void setFlightNumber(String flightNumber) { this.flightNumber = flightNumber; }
}