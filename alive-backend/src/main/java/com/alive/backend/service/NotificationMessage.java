package com.alive.backend.service;

public record NotificationMessage(String receiverTarget, String channel, String content) {
}
