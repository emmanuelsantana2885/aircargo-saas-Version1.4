package com.aircargo.warehouseservice.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class WarehouseReceiptDTO {

    private UUID id;
    private UUID airlineId;
    private UUID mawbId;
    private String mawbNumber;
    private UUID createdByUserId;
    private String gatewayCfs;
    private String shipperName;
    private String consigneeName;
    private String agentName;
    private String origin;
    private String destination;
    @PositiveOrZero
    private Integer awbReportedPieces;
    @PositiveOrZero
    private BigDecimal mawbWeightGreatest;
    @PositiveOrZero
    private BigDecimal shipperReportedWeight;
    private OffsetDateTime startDatetime;
    private OffsetDateTime receiptDate;
    private Boolean cashOnly;
    private Boolean bookedInAcoms;
    private Boolean docsProvided;
    private Boolean customsCompleted;
    private Boolean preBuilt;
    private Boolean looseTender;
    @PositiveOrZero
    private Integer pieceCount;
    private Integer dimFactorDom;
    private Integer dimFactorIntl;
    private String chargeableMethod;
    @PositiveOrZero
    private BigDecimal roundUpKg;
    @PositiveOrZero
    private BigDecimal roundUpLbs;
    @PositiveOrZero
    private BigDecimal minChargeableKg;
    @PositiveOrZero
    private BigDecimal minChargeableLbs;
    @PositiveOrZero
    private BigDecimal actualWeightLbs;
    @PositiveOrZero
    private BigDecimal actualWeightKg;
    @PositiveOrZero
    private BigDecimal chargeableWeightLbs;
    @PositiveOrZero
    private BigDecimal chargeableWeightKg;
    private String shipperComment;
    private String observations;
    private String remarks;
    private String createdByName;
    private String deliveredByName;
    private String deliveredByIdNum;
    private String deliveredByIdDocUrl;
    private String deliveredBySigUrl;
    private String receivedByName;
    private String receivedByIdNum;
    private String receivedByIdDocUrl;
    private String receivedBySigUrl;
    private String brokerName;
    private String brokerIdNum;
    private String brokerIdDocUrl;
    private String brokerSigUrl;
    private String receiptDocUrl;
    private String dockSignature;
    private String supportingDocs;
    private UUID hawbId;
    private String printName;
    private byte[] excelData;
    private byte[] pdfData;
    private UUID correctionOfId;
    private Integer correctionNumber;
    private Boolean superseded;
    private String correctionReason;
    private String correctedByName;
    private String status;
    private String driverSignatures;
    private String operationalChecks;
    private String coldChain;
    private String duaNumber;
    private BigDecimal receivedTempC;
    private Boolean coldChainOk;
    private String sealNumber;
    private String dockBay;
    @Valid
    private List<ReceiptPieceDTO> pieces;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAirlineId() { return airlineId; }
    public void setAirlineId(UUID airlineId) { this.airlineId = airlineId; }
    public UUID getMawbId() { return mawbId; }
    public void setMawbId(UUID mawbId) { this.mawbId = mawbId; }
    public String getMawbNumber() { return mawbNumber; }
    public void setMawbNumber(String mawbNumber) { this.mawbNumber = mawbNumber; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(UUID createdByUserId) { this.createdByUserId = createdByUserId; }
    public String getGatewayCfs() { return gatewayCfs; }
    public void setGatewayCfs(String gatewayCfs) { this.gatewayCfs = gatewayCfs; }
    public String getShipperName() { return shipperName; }
    public void setShipperName(String shipperName) { this.shipperName = shipperName; }
    public String getConsigneeName() { return consigneeName; }
    public void setConsigneeName(String consigneeName) { this.consigneeName = consigneeName; }
    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public Integer getAwbReportedPieces() { return awbReportedPieces; }
    public void setAwbReportedPieces(Integer awbReportedPieces) { this.awbReportedPieces = awbReportedPieces; }
    public BigDecimal getMawbWeightGreatest() { return mawbWeightGreatest; }
    public void setMawbWeightGreatest(BigDecimal mawbWeightGreatest) { this.mawbWeightGreatest = mawbWeightGreatest; }
    public BigDecimal getShipperReportedWeight() { return shipperReportedWeight; }
    public void setShipperReportedWeight(BigDecimal shipperReportedWeight) { this.shipperReportedWeight = shipperReportedWeight; }
    public OffsetDateTime getStartDatetime() { return startDatetime; }
    public void setStartDatetime(OffsetDateTime startDatetime) { this.startDatetime = startDatetime; }
    public OffsetDateTime getReceiptDate() { return receiptDate; }
    public void setReceiptDate(OffsetDateTime receiptDate) { this.receiptDate = receiptDate; }
    public Boolean getCashOnly() { return cashOnly; }
    public void setCashOnly(Boolean cashOnly) { this.cashOnly = cashOnly; }
    public Boolean getBookedInAcoms() { return bookedInAcoms; }
    public void setBookedInAcoms(Boolean bookedInAcoms) { this.bookedInAcoms = bookedInAcoms; }
    public Boolean getDocsProvided() { return docsProvided; }
    public void setDocsProvided(Boolean docsProvided) { this.docsProvided = docsProvided; }
    public Boolean getCustomsCompleted() { return customsCompleted; }
    public void setCustomsCompleted(Boolean customsCompleted) { this.customsCompleted = customsCompleted; }
    public Boolean getPreBuilt() { return preBuilt; }
    public void setPreBuilt(Boolean preBuilt) { this.preBuilt = preBuilt; }
    public Boolean getLooseTender() { return looseTender; }
    public void setLooseTender(Boolean looseTender) { this.looseTender = looseTender; }
    public Integer getPieceCount() { return pieceCount; }
    public void setPieceCount(Integer pieceCount) { this.pieceCount = pieceCount; }
    public Integer getDimFactorDom() { return dimFactorDom; }
    public void setDimFactorDom(Integer dimFactorDom) { this.dimFactorDom = dimFactorDom; }
    public Integer getDimFactorIntl() { return dimFactorIntl; }
    public void setDimFactorIntl(Integer dimFactorIntl) { this.dimFactorIntl = dimFactorIntl; }
    public String getChargeableMethod() { return chargeableMethod; }
    public void setChargeableMethod(String chargeableMethod) { this.chargeableMethod = chargeableMethod; }
    public BigDecimal getRoundUpKg() { return roundUpKg; }
    public void setRoundUpKg(BigDecimal roundUpKg) { this.roundUpKg = roundUpKg; }
    public BigDecimal getRoundUpLbs() { return roundUpLbs; }
    public void setRoundUpLbs(BigDecimal roundUpLbs) { this.roundUpLbs = roundUpLbs; }
    public BigDecimal getMinChargeableKg() { return minChargeableKg; }
    public void setMinChargeableKg(BigDecimal minChargeableKg) { this.minChargeableKg = minChargeableKg; }
    public BigDecimal getMinChargeableLbs() { return minChargeableLbs; }
    public void setMinChargeableLbs(BigDecimal minChargeableLbs) { this.minChargeableLbs = minChargeableLbs; }
    public BigDecimal getActualWeightLbs() { return actualWeightLbs; }
    public void setActualWeightLbs(BigDecimal actualWeightLbs) { this.actualWeightLbs = actualWeightLbs; }
    public BigDecimal getActualWeightKg() { return actualWeightKg; }
    public void setActualWeightKg(BigDecimal actualWeightKg) { this.actualWeightKg = actualWeightKg; }
    public BigDecimal getChargeableWeightLbs() { return chargeableWeightLbs; }
    public void setChargeableWeightLbs(BigDecimal chargeableWeightLbs) { this.chargeableWeightLbs = chargeableWeightLbs; }
    public BigDecimal getChargeableWeightKg() { return chargeableWeightKg; }
    public void setChargeableWeightKg(BigDecimal chargeableWeightKg) { this.chargeableWeightKg = chargeableWeightKg; }
    public String getShipperComment() { return shipperComment; }
    public void setShipperComment(String shipperComment) { this.shipperComment = shipperComment; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    public String getDeliveredByName() { return deliveredByName; }
    public void setDeliveredByName(String deliveredByName) { this.deliveredByName = deliveredByName; }
    public String getDeliveredByIdNum() { return deliveredByIdNum; }
    public void setDeliveredByIdNum(String deliveredByIdNum) { this.deliveredByIdNum = deliveredByIdNum; }
    public String getDeliveredByIdDocUrl() { return deliveredByIdDocUrl; }
    public void setDeliveredByIdDocUrl(String deliveredByIdDocUrl) { this.deliveredByIdDocUrl = deliveredByIdDocUrl; }
    public String getDeliveredBySigUrl() { return deliveredBySigUrl; }
    public void setDeliveredBySigUrl(String deliveredBySigUrl) { this.deliveredBySigUrl = deliveredBySigUrl; }
    public String getReceivedByName() { return receivedByName; }
    public void setReceivedByName(String receivedByName) { this.receivedByName = receivedByName; }
    public String getReceivedByIdNum() { return receivedByIdNum; }
    public void setReceivedByIdNum(String receivedByIdNum) { this.receivedByIdNum = receivedByIdNum; }
    public String getReceivedByIdDocUrl() { return receivedByIdDocUrl; }
    public void setReceivedByIdDocUrl(String receivedByIdDocUrl) { this.receivedByIdDocUrl = receivedByIdDocUrl; }
    public String getReceivedBySigUrl() { return receivedBySigUrl; }
    public void setReceivedBySigUrl(String receivedBySigUrl) { this.receivedBySigUrl = receivedBySigUrl; }
    public String getBrokerName() { return brokerName; }
    public void setBrokerName(String brokerName) { this.brokerName = brokerName; }
    public String getBrokerIdNum() { return brokerIdNum; }
    public void setBrokerIdNum(String brokerIdNum) { this.brokerIdNum = brokerIdNum; }
    public String getBrokerIdDocUrl() { return brokerIdDocUrl; }
    public void setBrokerIdDocUrl(String brokerIdDocUrl) { this.brokerIdDocUrl = brokerIdDocUrl; }
    public String getBrokerSigUrl() { return brokerSigUrl; }
    public void setBrokerSigUrl(String brokerSigUrl) { this.brokerSigUrl = brokerSigUrl; }
    public String getReceiptDocUrl() { return receiptDocUrl; }
    public void setReceiptDocUrl(String receiptDocUrl) { this.receiptDocUrl = receiptDocUrl; }
    public String getDockSignature() { return dockSignature; }
    public void setDockSignature(String dockSignature) { this.dockSignature = dockSignature; }
    public String getSupportingDocs() { return supportingDocs; }
    public void setSupportingDocs(String supportingDocs) { this.supportingDocs = supportingDocs; }
    public UUID getHawbId() { return hawbId; }
    public void setHawbId(UUID hawbId) { this.hawbId = hawbId; }
    public String getPrintName() { return printName; }
    public void setPrintName(String printName) { this.printName = printName; }
    public byte[] getExcelData() { return excelData; }
    public void setExcelData(byte[] excelData) { this.excelData = excelData; }
    public byte[] getPdfData() { return pdfData; }
    public void setPdfData(byte[] pdfData) { this.pdfData = pdfData; }
    public UUID getCorrectionOfId() { return correctionOfId; }
    public void setCorrectionOfId(UUID correctionOfId) { this.correctionOfId = correctionOfId; }
    public Integer getCorrectionNumber() { return correctionNumber; }
    public void setCorrectionNumber(Integer correctionNumber) { this.correctionNumber = correctionNumber; }
    public Boolean getSuperseded() { return superseded; }
    public void setSuperseded(Boolean superseded) { this.superseded = superseded; }
    public String getCorrectionReason() { return correctionReason; }
    public void setCorrectionReason(String correctionReason) { this.correctionReason = correctionReason; }
    public String getCorrectedByName() { return correctedByName; }
    public void setCorrectedByName(String correctedByName) { this.correctedByName = correctedByName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDriverSignatures() { return driverSignatures; }
    public void setDriverSignatures(String driverSignatures) { this.driverSignatures = driverSignatures; }
    public String getOperationalChecks() { return operationalChecks; }
    public void setOperationalChecks(String operationalChecks) { this.operationalChecks = operationalChecks; }
    public String getColdChain() { return coldChain; }
    public void setColdChain(String coldChain) { this.coldChain = coldChain; }
    public String getDuaNumber() { return duaNumber; }
    public void setDuaNumber(String duaNumber) { this.duaNumber = duaNumber; }
    public BigDecimal getReceivedTempC() { return receivedTempC; }
    public void setReceivedTempC(BigDecimal receivedTempC) { this.receivedTempC = receivedTempC; }
    public Boolean getColdChainOk() { return coldChainOk; }
    public void setColdChainOk(Boolean coldChainOk) { this.coldChainOk = coldChainOk; }
    public String getSealNumber() { return sealNumber; }
    public void setSealNumber(String sealNumber) { this.sealNumber = sealNumber; }
    public String getDockBay() { return dockBay; }
    public void setDockBay(String dockBay) { this.dockBay = dockBay; }
    public List<ReceiptPieceDTO> getPieces() { return pieces; }
    public void setPieces(List<ReceiptPieceDTO> pieces) { this.pieces = pieces; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static WarehouseReceiptDTO fromDomain(com.aircargo.warehouseservice.domain.model.WarehouseReceipt receipt) {
        if (receipt == null) return null;
        WarehouseReceiptDTO dto = new WarehouseReceiptDTO();
        dto.setId(receipt.getId());
        dto.setAirlineId(receipt.getAirlineId());
        dto.setMawbId(receipt.getMawbId());
        dto.setMawbNumber(receipt.getMawbNumber());
        dto.setCreatedByUserId(receipt.getCreatedByUserId());
        dto.setGatewayCfs(receipt.getGatewayCfs());
        dto.setShipperName(receipt.getShipperName());
        dto.setConsigneeName(receipt.getConsigneeName());
        dto.setAgentName(receipt.getAgentName());
        dto.setOrigin(receipt.getOrigin());
        dto.setDestination(receipt.getDestination());
        dto.setAwbReportedPieces(receipt.getAwbReportedPieces());
        dto.setMawbWeightGreatest(receipt.getMawbWeightGreatest());
        dto.setShipperReportedWeight(receipt.getShipperReportedWeight());
        dto.setStartDatetime(receipt.getStartDatetime());
        dto.setReceiptDate(receipt.getReceiptDate());
        dto.setCashOnly(receipt.getCashOnly());
        dto.setBookedInAcoms(receipt.getBookedInAcoms());
        dto.setDocsProvided(receipt.getDocsProvided());
        dto.setCustomsCompleted(receipt.getCustomsCompleted());
        dto.setPreBuilt(receipt.getPreBuilt());
        dto.setLooseTender(receipt.getLooseTender());
        dto.setPieceCount(receipt.getPieceCount());
        dto.setDimFactorDom(receipt.getDimFactorDom());
        dto.setDimFactorIntl(receipt.getDimFactorIntl());
        dto.setChargeableMethod(receipt.getChargeableMethod());
        dto.setRoundUpKg(receipt.getRoundUpKg());
        dto.setRoundUpLbs(receipt.getRoundUpLbs());
        dto.setMinChargeableKg(receipt.getMinChargeableKg());
        dto.setMinChargeableLbs(receipt.getMinChargeableLbs());
        dto.setActualWeightLbs(receipt.getActualWeightLbs());
        dto.setActualWeightKg(receipt.getActualWeightKg());
        dto.setChargeableWeightLbs(receipt.getChargeableWeightLbs());
        dto.setChargeableWeightKg(receipt.getChargeableWeightKg());
        dto.setShipperComment(receipt.getShipperComment());
        dto.setObservations(receipt.getObservations());
        dto.setRemarks(receipt.getRemarks());
        dto.setCreatedByName(receipt.getCreatedByName());
        dto.setDeliveredByName(receipt.getDeliveredByName());
        dto.setDeliveredByIdNum(receipt.getDeliveredByIdNum());
        dto.setDeliveredByIdDocUrl(receipt.getDeliveredByIdDocUrl());
        dto.setDeliveredBySigUrl(receipt.getDeliveredBySigUrl());
        dto.setReceivedByName(receipt.getReceivedByName());
        dto.setReceivedByIdNum(receipt.getReceivedByIdNum());
        dto.setReceivedByIdDocUrl(receipt.getReceivedByIdDocUrl());
        dto.setReceivedBySigUrl(receipt.getReceivedBySigUrl());
        dto.setBrokerName(receipt.getBrokerName());
        dto.setBrokerIdNum(receipt.getBrokerIdNum());
        dto.setBrokerIdDocUrl(receipt.getBrokerIdDocUrl());
        dto.setBrokerSigUrl(receipt.getBrokerSigUrl());
        dto.setReceiptDocUrl(receipt.getReceiptDocUrl());
        dto.setDockSignature(receipt.getDockSignature());
        dto.setSupportingDocs(receipt.getSupportingDocs());
        dto.setHawbId(receipt.getHawbId());
        dto.setPrintName(receipt.getPrintName());
        dto.setCorrectionOfId(receipt.getCorrectionOfId());
        dto.setCorrectionNumber(receipt.getCorrectionNumber());
        dto.setSuperseded(receipt.getSuperseded());
        dto.setCorrectionReason(receipt.getCorrectionReason());
        dto.setCorrectedByName(receipt.getCorrectedByName());
        dto.setStatus(receipt.getStatus());
        dto.setDriverSignatures(receipt.getDriverSignatures());
        dto.setOperationalChecks(receipt.getOperationalChecks());
        dto.setColdChain(receipt.getColdChain());
        dto.setDuaNumber(receipt.getDuaNumber());
        dto.setReceivedTempC(receipt.getReceivedTempC());
        dto.setColdChainOk(receipt.getColdChainOk());
        dto.setSealNumber(receipt.getSealNumber());
        dto.setDockBay(receipt.getDockBay());
        dto.setCreatedAt(receipt.getCreatedAt());
        dto.setUpdatedAt(receipt.getUpdatedAt());
        return dto;
    }

    public static com.aircargo.warehouseservice.domain.model.WarehouseReceipt toDomain(WarehouseReceiptDTO dto) {
        if (dto == null) return null;
        com.aircargo.warehouseservice.domain.model.WarehouseReceipt receipt = new com.aircargo.warehouseservice.domain.model.WarehouseReceipt();
        receipt.setId(dto.getId());
        receipt.setAirlineId(dto.getAirlineId());
        receipt.setMawbId(dto.getMawbId());
        receipt.setMawbNumber(dto.getMawbNumber());
        receipt.setCreatedByUserId(dto.getCreatedByUserId());
        receipt.setGatewayCfs(dto.getGatewayCfs());
        receipt.setShipperName(dto.getShipperName());
        receipt.setConsigneeName(dto.getConsigneeName());
        receipt.setAgentName(dto.getAgentName());
        receipt.setOrigin(dto.getOrigin());
        receipt.setDestination(dto.getDestination());
        receipt.setAwbReportedPieces(dto.getAwbReportedPieces());
        receipt.setMawbWeightGreatest(dto.getMawbWeightGreatest());
        receipt.setShipperReportedWeight(dto.getShipperReportedWeight());
        receipt.setStartDatetime(dto.getStartDatetime());
        receipt.setReceiptDate(dto.getReceiptDate());
        receipt.setCashOnly(dto.getCashOnly());
        receipt.setBookedInAcoms(dto.getBookedInAcoms());
        receipt.setDocsProvided(dto.getDocsProvided());
        receipt.setCustomsCompleted(dto.getCustomsCompleted());
        receipt.setPreBuilt(dto.getPreBuilt());
        receipt.setLooseTender(dto.getLooseTender());
        receipt.setPieceCount(dto.getPieceCount());
        receipt.setDimFactorDom(dto.getDimFactorDom());
        receipt.setDimFactorIntl(dto.getDimFactorIntl());
        receipt.setChargeableMethod(dto.getChargeableMethod());
        receipt.setRoundUpKg(dto.getRoundUpKg());
        receipt.setRoundUpLbs(dto.getRoundUpLbs());
        receipt.setMinChargeableKg(dto.getMinChargeableKg());
        receipt.setMinChargeableLbs(dto.getMinChargeableLbs());
        receipt.setActualWeightLbs(dto.getActualWeightLbs());
        receipt.setActualWeightKg(dto.getActualWeightKg());
        receipt.setChargeableWeightLbs(dto.getChargeableWeightLbs());
        receipt.setChargeableWeightKg(dto.getChargeableWeightKg());
        receipt.setShipperComment(dto.getShipperComment());
        receipt.setObservations(dto.getObservations());
        receipt.setRemarks(dto.getRemarks());
        receipt.setCreatedByName(dto.getCreatedByName());
        receipt.setDeliveredByName(dto.getDeliveredByName());
        receipt.setDeliveredByIdNum(dto.getDeliveredByIdNum());
        receipt.setDeliveredByIdDocUrl(dto.getDeliveredByIdDocUrl());
        receipt.setDeliveredBySigUrl(dto.getDeliveredBySigUrl());
        receipt.setReceivedByName(dto.getReceivedByName());
        receipt.setReceivedByIdNum(dto.getReceivedByIdNum());
        receipt.setReceivedByIdDocUrl(dto.getReceivedByIdDocUrl());
        receipt.setReceivedBySigUrl(dto.getReceivedBySigUrl());
        receipt.setBrokerName(dto.getBrokerName());
        receipt.setBrokerIdNum(dto.getBrokerIdNum());
        receipt.setBrokerIdDocUrl(dto.getBrokerIdDocUrl());
        receipt.setBrokerSigUrl(dto.getBrokerSigUrl());
        receipt.setReceiptDocUrl(dto.getReceiptDocUrl());
        receipt.setDockSignature(dto.getDockSignature());
        receipt.setSupportingDocs(dto.getSupportingDocs());
        receipt.setHawbId(dto.getHawbId());
        receipt.setPrintName(dto.getPrintName());
        receipt.setCorrectionOfId(dto.getCorrectionOfId());
        receipt.setCorrectionNumber(dto.getCorrectionNumber());
        receipt.setSuperseded(dto.getSuperseded());
        receipt.setCorrectionReason(dto.getCorrectionReason());
        receipt.setCorrectedByName(dto.getCorrectedByName());
        receipt.setStatus(dto.getStatus() != null ? dto.getStatus() : "EMITTED");
        receipt.setDriverSignatures(dto.getDriverSignatures());
        receipt.setOperationalChecks(dto.getOperationalChecks());
        receipt.setColdChain(dto.getColdChain());
        receipt.setDuaNumber(dto.getDuaNumber());
        receipt.setReceivedTempC(dto.getReceivedTempC());
        receipt.setColdChainOk(dto.getColdChainOk());
        receipt.setSealNumber(dto.getSealNumber());
        receipt.setDockBay(dto.getDockBay());
        return receipt;
    }
}