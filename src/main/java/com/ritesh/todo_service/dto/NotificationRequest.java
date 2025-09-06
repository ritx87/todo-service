package com.ritesh.todo_service.dto;

import lombok.Builder;
import lombok.With;

@Builder
@With
public record NotificationRequest(String to,
                                  String subject,
                                  String message,
                                  String type) {}
