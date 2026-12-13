package com.myapp.myapp.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.myapp.myapp.dto.AuditLogResponse;
import com.myapp.myapp.dto.PageResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.model.AuditLog;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.AuditLogRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.util.PaginationUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private static final int MAX_ENTITY_ID_LENGTH = 64;

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional
    public void record(Long actorUserId, String action, String entityType, String entityId, Map<String, Object> metadata) {
        User actor = actorUserId != null ? userRepository.findById(actorUserId).orElse(null) : null;
        record(actor, action, entityType, entityId, metadata);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordInNewTransaction(
            Long actorUserId,
            String action,
            String entityType,
            String entityId,
            Map<String, Object> metadata) {
        User actor = actorUserId != null ? userRepository.findById(actorUserId).orElse(null) : null;
        saveLog(actor, action, entityType, entityId, metadata);
    }

    @Transactional
    public void record(User actor, String action, String entityType, String entityId, Map<String, Object> metadata) {
        saveLog(actor, action, entityType, entityId, metadata);
    }

    private void saveLog(User actor, String action, String entityType, String entityId, Map<String, Object> metadata) {
        AuditLog log = new AuditLog();
        log.setActorUser(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(truncateEntityId(entityId));
        log.setMetadata(metadata != null ? new LinkedHashMap<>(metadata) : new LinkedHashMap<>());
        auditLogRepository.save(log);
    }

    private String truncateEntityId(String entityId) {
        if (entityId == null) {
            return "unknown";
        }
        return entityId.length() <= MAX_ENTITY_ID_LENGTH
                ? entityId
                : entityId.substring(0, MAX_ENTITY_ID_LENGTH);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> getAuditLogs(
            String action,
            String entityType,
            Long actorUserId,
            Instant from,
            Instant to,
            int page,
            int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Khoảng thời gian không hợp lệ: from phải nhỏ hơn hoặc bằng to");
        }

        Pageable pageable = PaginationUtils.createPageable(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(action)) {
                predicates.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase(Locale.ROOT)));
            }
            if (StringUtils.hasText(entityType)) {
                predicates.add(cb.equal(cb.upper(root.get("entityType")), entityType.trim().toUpperCase(Locale.ROOT)));
            }
            if (actorUserId != null) {
                predicates.add(cb.equal(root.get("actorUser").get("id"), actorUserId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<AuditLogResponse> mapped = auditLogRepository
                .findAll(spec, pageable)
                .map(entry -> new AuditLogResponse(
                        entry.getId(),
                        entry.getActorUser() != null ? entry.getActorUser().getId() : null,
                        entry.getActorUser() != null ? entry.getActorUser().getEmail() : null,
                        entry.getAction(),
                        entry.getEntityType(),
                        entry.getEntityId(),
                        entry.getMetadata(),
                        entry.getCreatedAt()));
        return PageResponse.from(mapped);
    }
}

