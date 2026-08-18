package com.holos.provider.crm;

public record CrmSyncRequest(String customerPhoneNumber, String customerName, String summary) {
}
