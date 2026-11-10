package com.example.authentication_system.clientmanager;

import java.util.Map;

/** Published via ApplicationEventPublisher; the audit module will persist these later. Never put secrets in details. */
public record ClientAuditEvent(String type, String clientId, String actorId, Map<String, Object> details) {}
