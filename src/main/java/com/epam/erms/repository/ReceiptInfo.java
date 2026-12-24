package com.epam.erms.repository;

public record ReceiptInfo(Long id, Long lineItemId, String fileName, String contentType, long fileSize) {
}
