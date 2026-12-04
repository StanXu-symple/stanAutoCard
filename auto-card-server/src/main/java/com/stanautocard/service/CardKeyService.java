package com.stanautocard.service;

import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.PageResult;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.model.entity.CardKey;
import com.stanautocard.model.entity.RechargePlan;
import com.stanautocard.model.enums.CardKeyStatus;
import com.stanautocard.repository.CardKeyRepository;
import com.stanautocard.repository.RechargePlanRepository;
import com.stanautocard.util.TimeFormatUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 充值卡密仓库管理服务：负责高强度卡密批量生成、手工批量导入、导出、状态管理及前台百条批量查询。
 */
@Service
public class CardKeyService {

    private final CardKeyRepository cardKeyRepository;
    private final RechargePlanRepository planRepository;
    private final PortalSettingService portalSettingService;
    private final SecureRandom secureRandom = new SecureRandom();

    public CardKeyService(
            CardKeyRepository cardKeyRepository,
            RechargePlanRepository planRepository,
            PortalSettingService portalSettingService
    ) {
        this.cardKeyRepository = cardKeyRepository;
        this.planRepository = planRepository;
        this.portalSettingService = portalSettingService;
    }

    /**
     * 前台公共批量查询卡密状态（严格限制最多 100 个，保持用户输入顺序返回）。
     */
    @Transactional(readOnly = true)
    public List<PortalDtos.CardPublicStatusItem> batchQueryPublicStatus(PortalDtos.BatchQueryCardsRequest req) {
        if (req == null || req.cardCodes() == null || req.cardCodes().isEmpty()) {
            throw new BusinessException(MessageConstants.ERR_BATCH_QUERY_EMPTY);
        }
        Set<String> normalizedCodes = new LinkedHashSet<>();
        for (String raw : req.cardCodes()) {
            if (raw != null && !raw.isBlank()) {
                normalizedCodes.add(normalizeCardCode(raw));
            }
        }
        if (normalizedCodes.isEmpty()) {
            throw new BusinessException(MessageConstants.ERR_BATCH_QUERY_EMPTY);
        }
        if (normalizedCodes.size() > CardTaskConstants.MAX_PUBLIC_BATCH_QUERY_SIZE) {
            throw new BusinessException(MessageConstants.ERR_BATCH_QUERY_LIMIT);
        }

        Map<String, CardKey> foundMap = new HashMap<>();
        for (CardKey card : cardKeyRepository.findByCardCodeIn(normalizedCodes)) {
            foundMap.put(card.getCardCode(), card);
        }

        Map<Long, String> planNameCache = loadPlanNameMap();
        List<PortalDtos.CardPublicStatusItem> results = new ArrayList<>(normalizedCodes.size());
        for (String code : normalizedCodes) {
            CardKey card = foundMap.get(code);
            if (card == null) {
                results.add(new PortalDtos.CardPublicStatusItem(
                        code,
                        false,
                        null,
                        MessageConstants.LABEL_CARD_NOT_EXIST,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                ));
            } else {
                results.add(new PortalDtos.CardPublicStatusItem(
                        card.getCardCode(),
                        true,
                        card.getStatus().name(),
                        card.getStatus().getLabel(),
                        card.getStatus().isRedeemable(),
                        card.getAgentCode(),
                        portalSettingService.resolveAgentName(card.getAgentCode()),
                        portalSettingService.resolveAgentRoutePath(card.getAgentCode()),
                        planNameCache.getOrDefault(card.getPlanId(), ""),
                        card.getLastTaskNo(),
                        card.getUsedAt()
                ));
            }
        }
        return results;
    }

    /**
     * 后台批量自动生成高强度不重复充值卡密。
     */
    @Transactional
    public AdminDtos.BatchCardsResultResponse generateCards(AdminDtos.GenerateCardsRequest req) {
        if (req.count() < CardTaskConstants.MIN_GENERATE_COUNT || req.count() > CardTaskConstants.MAX_GENERATE_COUNT) {
            throw new BusinessException(MessageConstants.ERR_GENERATE_COUNT_RANGE);
        }
        RechargePlan plan = portalSettingService.getRequiredPlan(req.planId());
        String prefix = sanitizePrefix(req.customPrefix(), plan.getAgentCode());
        String batchNo = buildBatchNo();
        String now = TimeFormatUtils.nowStandard();

        List<CardKey> entities = new ArrayList<>(req.count());
        List<String> codes = new ArrayList<>(req.count());
        Set<String> localDedup = new LinkedHashSet<>();

        while (entities.size() < req.count()) {
            String candidate = buildRandomCardCode(prefix);
            if (localDedup.contains(candidate) || cardKeyRepository.existsByCardCode(candidate)) {
                continue;
            }
            localDedup.add(candidate);
            CardKey card = new CardKey();
            card.setCardCode(candidate);
            card.setBatchNo(batchNo);
            card.setPlanId(plan.getId());
            card.setAgentCode(plan.getAgentCode());
            card.setStatus(CardKeyStatus.UNUSED);
            card.setRemark(trimToNull(req.remark()));
            card.setCreatedAt(now);
            card.setUpdatedAt(now);
            entities.add(card);
            codes.add(candidate);
        }

        cardKeyRepository.saveAll(entities);
        return new AdminDtos.BatchCardsResultResponse(batchNo, entities.size(), 0, codes);
    }

    /**
     * 后台手工批量导入外部充值卡密（按换行或逗号拆分，自动跳过已存在卡密）。
     */
    @Transactional
    public AdminDtos.BatchCardsResultResponse importCards(AdminDtos.ImportCardsRequest req) {
        RechargePlan plan = portalSettingService.getRequiredPlan(req.planId());
        String[] rawTokens = req.rawCodesText().split(CardTaskConstants.IMPORT_SPLIT_REGEX);
        Set<String> uniqueInput = new LinkedHashSet<>();
        for (String token : rawTokens) {
            if (token != null && !token.isBlank()) {
                String normalized = normalizeCardCode(token);
                if (normalized.length() >= CardTaskConstants.MIN_CARD_CODE_LENGTH
                        && normalized.length() <= CardTaskConstants.MAX_CARD_CODE_LENGTH) {
                    uniqueInput.add(normalized);
                }
            }
        }
        if (uniqueInput.isEmpty()) {
            throw new BusinessException(MessageConstants.ERR_IMPORT_EMPTY);
        }
        if (uniqueInput.size() > CardTaskConstants.MAX_IMPORT_COUNT) {
            throw new BusinessException(MessageConstants.ERR_IMPORT_LIMIT);
        }

        String batchNo = buildBatchNo();
        String now = TimeFormatUtils.nowStandard();
        List<CardKey> toSave = new ArrayList<>();
        List<String> createdCodes = new ArrayList<>();
        int skipped = 0;

        for (String code : uniqueInput) {
            if (cardKeyRepository.existsByCardCode(code)) {
                skipped++;
                continue;
            }
            CardKey card = new CardKey();
            card.setCardCode(code);
            card.setBatchNo(batchNo);
            card.setPlanId(plan.getId());
            card.setAgentCode(plan.getAgentCode());
            card.setStatus(CardKeyStatus.UNUSED);
            card.setRemark(trimToNull(req.remark()));
            card.setCreatedAt(now);
            card.setUpdatedAt(now);
            toSave.add(card);
            createdCodes.add(code);
        }

        if (!toSave.isEmpty()) {
            cardKeyRepository.saveAll(toSave);
        }
        return new AdminDtos.BatchCardsResultResponse(batchNo, toSave.size(), skipped, createdCodes);
    }

    /**
     * 管理后台多条件分页查询卡密列表。
     */
    @Transactional(readOnly = true)
    public PageResult<AdminDtos.AdminCardView> queryAdminCards(
            String agentCode,
            Long planId,
            CardKeyStatus status,
            String batchNo,
            String keyword,
            int page,
            int size
    ) {
        int safePage = Math.max(page, CardTaskConstants.DEFAULT_PAGE_INDEX);
        int safeSize = Math.min(Math.max(size, 1), CardTaskConstants.MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));

        Specification<CardKey> spec = buildFilterSpec(agentCode, planId, status, batchNo, keyword);
        Page<CardKey> resultPage = cardKeyRepository.findAll(spec, pageable);
        Map<Long, String> planNames = loadPlanNameMap();

        List<AdminDtos.AdminCardView> items = resultPage.getContent()
                .stream()
                .map(card -> toAdminCardView(card, planNames))
                .toList();

        return new PageResult<>(
                items,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages()
        );
    }

    /**
     * 按筛选条件导出纯文本卡密清单（一行一码，可直接导入发卡商城或 Telegram 机器人）。
     */
    @Transactional(readOnly = true)
    public String exportCardCodesPlainText(
            String agentCode,
            Long planId,
            CardKeyStatus status,
            String batchNo,
            String keyword
    ) {
        Specification<CardKey> spec = buildFilterSpec(agentCode, planId, status, batchNo, keyword);
        List<CardKey> list = cardKeyRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "id"));
        StringBuilder sb = new StringBuilder();
        for (CardKey card : list) {
            sb.append(card.getCardCode()).append('\n');
        }
        return sb.toString();
    }

    /**
     * 管理员修改单张卡密状态（支持冻结 DISABLED 或解冻/重置为 UNUSED）。
     */
    @Transactional
    public AdminDtos.AdminCardView updateCardStatus(Long cardId, CardKeyStatus targetStatus) {
        CardKey card = cardKeyRepository.findById(cardId)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_CARD_NOT_FOUND));
        if (card.getStatus() == CardKeyStatus.USED) {
            throw new BusinessException(MessageConstants.ERR_USED_CARD_IMMUTABLE);
        }
        if (card.getStatus() == CardKeyStatus.RECHARGING) {
            throw new BusinessException(MessageConstants.ERR_RECHARGING_CARD_IMMUTABLE);
        }
        card.setStatus(targetStatus);
        card.setUpdatedAt(TimeFormatUtils.nowStandard());
        CardKey saved = cardKeyRepository.save(card);
        return toAdminCardView(saved, loadPlanNameMap());
    }

    /**
     * 删除未核销的卡密记录（保护已核销与执行中卡密不可物理删除）。
     */
    @Transactional
    public void deleteCard(Long cardId) {
        CardKey card = cardKeyRepository.findById(cardId)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_CARD_NOT_FOUND));
        if (card.getStatus() == CardKeyStatus.USED) {
            throw new BusinessException(MessageConstants.ERR_USED_CARD_IMMUTABLE);
        }
        if (card.getStatus() == CardKeyStatus.RECHARGING) {
            throw new BusinessException(MessageConstants.ERR_RECHARGING_CARD_IMMUTABLE);
        }
        cardKeyRepository.delete(card);
    }

    /**
     * 统一规范化卡密编码（去除首尾空白并转大写）。
     */
    public String normalizeCardCode(String rawCode) {
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    // ==================== 内部工具方法 ====================

    private Specification<CardKey> buildFilterSpec(
            String agentCode,
            Long planId,
            CardKeyStatus status,
            String batchNo,
            String keyword
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (agentCode != null && !agentCode.isBlank()) {
                predicates.add(cb.equal(root.get("agentCode"), agentCode.trim().toLowerCase(Locale.ROOT)));
            }
            if (planId != null) {
                predicates.add(cb.equal(root.get("planId"), planId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (batchNo != null && !batchNo.isBlank()) {
                predicates.add(cb.equal(root.get("batchNo"), batchNo.trim()));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toUpperCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.upper(root.get("cardCode")), pattern),
                        cb.like(cb.upper(root.get("remark")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AdminDtos.AdminCardView toAdminCardView(CardKey card, Map<Long, String> planNames) {
        return new AdminDtos.AdminCardView(
                card.getId(),
                card.getCardCode(),
                card.getBatchNo(),
                card.getPlanId(),
                planNames.getOrDefault(card.getPlanId(), ""),
                card.getAgentCode(),
                portalSettingService.resolveAgentName(card.getAgentCode()),
                card.getStatus(),
                card.getStatus().getLabel(),
                card.getLastTaskNo(),
                card.getRemark(),
                card.getUsedAt(),
                card.getCreatedAt(),
                card.getUpdatedAt()
        );
    }

    private Map<Long, String> loadPlanNameMap() {
        Map<Long, String> map = new HashMap<>();
        for (RechargePlan plan : planRepository.findAll()) {
            map.put(plan.getId(), plan.getPlanName());
        }
        return map;
    }

    private String sanitizePrefix(String customPrefix, String agentCode) {
        String candidate = (customPrefix != null && !customPrefix.isBlank())
                ? customPrefix.trim().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT)
                : agentCode.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (candidate.isEmpty()) {
            return CardTaskConstants.DEFAULT_CARD_PREFIX;
        }
        return candidate.length() > 6 ? candidate.substring(0, 6) : candidate;
    }

    private String buildRandomCardCode(String prefix) {
        StringBuilder sb = new StringBuilder(prefix);
        String alphabet = CardTaskConstants.CARD_ALPHABET;
        for (int seg = 0; seg < CardTaskConstants.CARD_SEGMENT_COUNT; seg++) {
            sb.append(CardTaskConstants.CARD_SEGMENT_HYPHEN);
            for (int i = 0; i < CardTaskConstants.CARD_SEGMENT_LENGTH; i++) {
                sb.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
            }
        }
        return sb.toString();
    }

    private String buildBatchNo() {
        String alphabet = CardTaskConstants.CARD_ALPHABET;
        StringBuilder rand = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            rand.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
        }
        return CardTaskConstants.BATCH_NO_PREFIX
                + CardTaskConstants.CARD_SEGMENT_HYPHEN
                + TimeFormatUtils.nowCompact()
                + CardTaskConstants.CARD_SEGMENT_HYPHEN
                + rand;
    }

    private String trimToNull(String raw) {
        return (raw == null || raw.isBlank()) ? null : raw.trim();
    }
}
