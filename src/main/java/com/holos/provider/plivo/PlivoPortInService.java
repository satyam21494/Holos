package com.holos.provider.plivo;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlivoPortInService {
    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");
    private final PlivoPortInOrderRepository repository;

    public PlivoPortInService(PlivoPortInOrderRepository repository) { this.repository = repository; }

    @Transactional
    public PlivoPortInOrder create(String tenantId, CreatePlivoPortInRequest request) {
        String country = request.countryIso().toUpperCase(Locale.ROOT);
        if (!country.equals("US") && !country.equals("CA")) {
            throw new IllegalArgumentException("Plivo port-in is currently supported by this workflow only for US and CA numbers.");
        }
        request.numbers().forEach(number -> {
            if (!E164.matcher(number).matches()) throw new IllegalArgumentException("Port-in numbers must be E.164 formatted.");
        });
        return repository.save(new PlivoPortInOrder(tenantId, country, String.join(",", request.numbers()),
                request.loaDocumentRef(), request.invoiceDocumentRef(), request.carrierAccountRef(),
                request.pin() != null && !request.pin().isBlank(), request.requestedDate()));
    }

    public List<PlivoPortInOrder> list(String tenantId) { return repository.findByTenantIdOrderByCreatedAtDesc(tenantId); }

    @Transactional public PlivoPortInOrder submit(String tenantId, Long id) {
        PlivoPortInOrder order = find(tenantId, id); order.submit(); return order;
    }

    @Transactional public PlivoPortInOrder updateStatus(String tenantId, Long id, PlivoPortInStatus status) {
        PlivoPortInOrder order = find(tenantId, id); order.setStatus(status); return order;
    }

    @Transactional public PlivoPortInOrder cancel(String tenantId, Long id) {
        PlivoPortInOrder order = find(tenantId, id); order.cancel(); return order;
    }

    private PlivoPortInOrder find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId).orElseThrow(() -> new IllegalArgumentException("Port order was not found for this tenant."));
    }
}
