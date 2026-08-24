package com.holos.omnichannel;

import com.holos.campaign.Campaign;
import com.holos.campaign.CampaignRepository;
import com.holos.campaign.CampaignTarget;
import com.holos.campaign.CampaignTargetRepository;
import com.holos.campaign.CampaignTargetStatus;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.provider.whatsapp.WhatsAppMessage;
import com.holos.provider.whatsapp.WhatsAppProviderPort;
import com.holos.service.TranscriptRedactor;
import com.holos.sessions.CallSessionRecord;
import com.holos.sessions.CallSessionRepository;
import com.holos.sessions.CallTranscriptEntryRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnifiedConversationService {

    private final ConversationSessionRepository sessionRepository;
    private final ConversationMessageRepository messageRepository;
    private final CallSessionRepository callSessionRepository;
    private final CallTranscriptEntryRepository transcriptRepository;
    private final CampaignRepository campaignRepository;
    private final CampaignTargetRepository campaignTargetRepository;
    private final TranscriptRedactor transcriptRedactor;
    private final SmsProviderPort smsProvider;
    private final WhatsAppProviderPort whatsAppProvider;

    public UnifiedConversationService(
            ConversationSessionRepository sessionRepository,
            ConversationMessageRepository messageRepository,
            CallSessionRepository callSessionRepository,
            CallTranscriptEntryRepository transcriptRepository,
            CampaignRepository campaignRepository,
            CampaignTargetRepository campaignTargetRepository,
            TranscriptRedactor transcriptRedactor,
            SmsProviderPort smsProvider,
            WhatsAppProviderPort whatsAppProvider
    ) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.callSessionRepository = callSessionRepository;
        this.transcriptRepository = transcriptRepository;
        this.campaignRepository = campaignRepository;
        this.campaignTargetRepository = campaignTargetRepository;
        this.transcriptRedactor = transcriptRedactor;
        this.smsProvider = smsProvider;
        this.whatsAppProvider = whatsAppProvider;
    }

    @Transactional
    public ConversationSession create(String tenantId, ConversationSessionRequest request) {
        String externalId = request.externalSessionId() == null || request.externalSessionId().isBlank()
                ? "conv-" + UUID.randomUUID() : request.externalSessionId().trim();
        ConversationSession session = sessionRepository.save(new ConversationSession(
                tenantId, externalId, request.channel(), request.customerId(), request.phoneNumber(), request.campaignId()));
        if (request.intent() != null && !request.intent().isBlank()) {
            session.updateIntent(request.intent().trim());
        }
        if (request.summary() != null && !request.summary().isBlank()) {
            session.updateSummary(transcriptRedactor.redact(request.summary().trim()));
        }
        return session;
    }

    @Transactional(readOnly = true)
    public ConversationSummaryResponse summaryFor(ConversationSession session) {
        return summary(session);
    }

    @Transactional
    public ConversationMessage addMessage(String tenantId, Long conversationId, ConversationMessageRequest request) {
        ConversationSession session = sessionRepository.findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        String content = transcriptRedactor.redact(request.content());
        int sequence = messageRepository.countByConversationId(conversationId) + 1;
        ConversationMessage message = messageRepository.save(new ConversationMessage(
                tenantId, conversationId, sequence, request.direction(), request.senderType().trim(), content));
        if (request.direction() == ConversationDirection.OUTBOUND) {
            try {
                sendOutbound(tenantId, session, content);
                message.markSent();
            } catch (RuntimeException exception) {
                message.markFailed();
            }
        }
        session.touch();
        sessionRepository.save(session);
        return messageRepository.save(message);
    }

    @Transactional
    public ConversationSession complete(String tenantId, Long conversationId) {
        ConversationSession session = sessionRepository.findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        session.complete();
        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> list(
            String tenantId, ConversationChannel channel, String search, int limit
    ) {
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<ConversationSummaryResponse> rows = new ArrayList<>();
        sessionRepository.findByTenantIdOrderByLastActivityAtDesc(tenantId).stream()
                .map(this::summary)
                .filter(row -> matches(row, channel, normalizedSearch))
                .forEach(rows::add);

        if (channel == null || channel == ConversationChannel.VOICE) {
            callSessionRepository.findByTenantIdOrderByStartedAtDesc(tenantId,
                            org.springframework.data.domain.PageRequest.of(0, Math.max(limit, 100)))
                    .getContent().stream()
                    .map(this::voiceSummary)
                    .filter(row -> matches(row, channel, normalizedSearch))
                    .forEach(rows::add);
        }

        if (channel == null || channel == ConversationChannel.CAMPAIGN) {
            campaignRepository.findByTenantIdOrderByIdDesc(tenantId).stream()
                    .flatMap(campaign -> campaignTargetRepository.findByCampaignId(campaign.getId()).stream()
                            .filter(target -> target.getCallSid() == null)
                            .map(target -> campaignSummary(campaign, target)))
                    .filter(row -> matches(row, channel, normalizedSearch))
                    .forEach(rows::add);
        }

        return rows.stream()
                .sorted(Comparator.comparing(ConversationSummaryResponse::lastActivityAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(Math.max(1, Math.min(limit, 200)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationDetailResponse detail(String tenantId, Long conversationId) {
        ConversationSession session = sessionRepository.findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        return new ConversationDetailResponse(
                summary(session),
                messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversationId).stream()
                        .map(ConversationMessageResponse::from).toList());
    }

    private void sendOutbound(String tenantId, ConversationSession session, String content) {
        if (session.getChannel() == ConversationChannel.SMS) {
            requirePhone(session);
            smsProvider.send(new SmsMessage(tenantId, session.getPhoneNumber(), content));
        } else if (session.getChannel() == ConversationChannel.WHATSAPP) {
            requirePhone(session);
            whatsAppProvider.send(new WhatsAppMessage(tenantId, session.getPhoneNumber(), content));
        }
    }

    private void requirePhone(ConversationSession session) {
        if (session.getPhoneNumber() == null || session.getPhoneNumber().isBlank()) {
            throw new IllegalArgumentException("SMS and WhatsApp sessions require a phone number");
        }
    }

    private ConversationSummaryResponse summary(ConversationSession session) {
        return new ConversationSummaryResponse(
                String.valueOf(session.getId()), session.getExternalSessionId(), session.getChannel(),
                session.getStatus(), session.getCustomerId(), session.getPhoneNumber(), session.getCampaignId(),
                session.getCurrentIntent(), session.getSummary(), messageRepository.countByConversationId(session.getId()),
                session.getStartedAt(), session.getLastActivityAt());
    }

    private ConversationSummaryResponse voiceSummary(CallSessionRecord call) {
        String sessionId = call.getSessionId();
        int messageCount = transcriptRepository.countBySessionId(sessionId);
        return new ConversationSummaryResponse(
                "voice:" + sessionId, sessionId, ConversationChannel.VOICE,
                call.getStatus() == null ? ConversationStatus.COMPLETED : mapStatus(call),
                call.getCustomerId(), call.getCallerPhoneNumber(), null, call.getCurrentIntent() == null ? null : call.getCurrentIntent().name(),
                call.isEscalationRequired() ? "Human handoff requested" : "Voice session", messageCount,
                call.getStartedAt(), call.getUpdatedAt() == null ? call.getStartedAt() : call.getUpdatedAt());
    }

    private ConversationSummaryResponse campaignSummary(Campaign campaign, CampaignTarget target) {
        Instant activity = target.getCompletedAt() != null ? target.getCompletedAt()
                : target.getDispatchedAt() != null ? target.getDispatchedAt() : campaign.getCreatedAt();
        return new ConversationSummaryResponse(
                "campaign:" + campaign.getId() + ":target:" + target.getId(),
                campaign.getName(), ConversationChannel.CAMPAIGN, mapCampaignStatus(target.getStatus()),
                null, target.getPhoneNumber(), campaign.getId(), "campaign_follow_up",
                campaign.getName() + " · " + target.getStatus().name().toLowerCase(Locale.ROOT),
                0, activity, activity);
    }

    private ConversationStatus mapStatus(CallSessionRecord call) {
        if (call.isEscalationRequired()) return ConversationStatus.HUMAN_HANDOFF;
        return switch (call.getStatus().name()) {
            case "ACTIVE", "IN_PROGRESS" -> ConversationStatus.ACTIVE;
            case "FAILED" -> ConversationStatus.FAILED;
            default -> ConversationStatus.COMPLETED;
        };
    }

    private ConversationStatus mapCampaignStatus(CampaignTargetStatus status) {
        return switch (Objects.requireNonNull(status)) {
            case COMPLETED -> ConversationStatus.COMPLETED;
            case FAILED -> ConversationStatus.FAILED;
            case CALLING -> ConversationStatus.ACTIVE;
            case PENDING -> ConversationStatus.WAITING;
        };
    }

    private boolean matches(ConversationSummaryResponse row, ConversationChannel channel, String search) {
        if (channel != null && row.channel() != channel) return false;
        if (search.isBlank()) return true;
        return String.join(" ", String.valueOf(row.externalSessionId()), String.valueOf(row.customerId()),
                        String.valueOf(row.phoneNumber()), String.valueOf(row.intent()), String.valueOf(row.summary()))
                .toLowerCase(Locale.ROOT).contains(search);
    }
}
