package com.aircargo.mawbservice.application.port;

import java.util.UUID;

public interface MawbEventPublisher {
    void mawbUpdated(UUID mawbId, String awbNumber, String commodityType, String status, String destination);
    void mawbStatusChanged(UUID mawbId, String awbNumber, String oldStatus, String newStatus);
}