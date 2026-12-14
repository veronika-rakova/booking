package ru.sfedu.booking.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.utils.CollectionUtils;
import ru.sfedu.booking.utils.EntityRules;

public class PromoCodeService {

    private static final Logger log = Logger.getLogger(PromoCodeService.class);

    public Optional<PromoCode> createPromoCode(List<PromoCode> promoCodes, String code, int discountPercent,
                                               LocalDate validFrom, LocalDate validTo) {
        log.debug("createPromoCode[0]: start, code = " + code + ", discountPercent = " + discountPercent
                + ", validFrom = " + validFrom + ", validTo = " + validTo);
        if (promoCodes == null || code == null || code.isBlank() || validFrom == null || validTo == null) {
            log.error("createPromoCode[1]: promoCodes, code, validFrom or validTo is empty");
            return Optional.empty();
        }
        if (!EntityRules.isValidPercent(discountPercent)) {
            log.error("createPromoCode[2]: discountPercent must be 1..100, got " + discountPercent);
            return Optional.empty();
        }
        if (validTo.isBefore(validFrom)) {
            log.error("createPromoCode[3]: validTo " + validTo + " is before validFrom " + validFrom);
            return Optional.empty();
        }
        String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
        log.debug("createPromoCode[4]: normalized code = " + normalizedCode);
        if (findByCode(promoCodes, normalizedCode).isPresent()) {
            log.warn("createPromoCode[5]: promo code " + normalizedCode + " already exists");
            return Optional.empty();
        }
        PromoCode promoCode = new PromoCode();
        promoCode.setId(CollectionUtils.nextId(promoCodes, PromoCode::getId));
        promoCode.setCode(normalizedCode);
        promoCode.setDiscountPercent(discountPercent);
        promoCode.setValidFrom(validFrom);
        promoCode.setValidTo(validTo);
        promoCode.setActive(true);
        promoCodes.add(promoCode);
        log.info("createPromoCode[6]: promo code created, id = " + promoCode.getId() + ", code = " + promoCode.getCode());
        return Optional.of(promoCode);
    }

    public Optional<PromoCode> deactivatePromoCode(List<PromoCode> promoCodes, String code) {
        log.debug("deactivatePromoCode[0]: start, code = " + code);
        if (promoCodes == null || code == null || code.isBlank()) {
            log.error("deactivatePromoCode[1]: promoCodes or code is empty");
            return Optional.empty();
        }
        Optional<PromoCode> found = findByCode(promoCodes, code);
        if (found.isEmpty()) {
            log.warn("deactivatePromoCode[2]: promo code " + code + " not found");
            return Optional.empty();
        }
        PromoCode promoCode = found.get();
        if (!promoCode.isActive()) {
            log.warn("deactivatePromoCode[3]: promo code " + promoCode.getCode() + " is already inactive");
            return found;
        }
        promoCode.setActive(false);
        log.info("deactivatePromoCode[4]: promo code " + promoCode.getCode() + " deactivated");
        return found;
    }

    Optional<PromoCode> findByCode(List<PromoCode> promoCodes, String code) {
        Optional<PromoCode> result = CollectionUtils.findFirst(promoCodes,
                promoCode -> promoCode.getCode() != null && promoCode.getCode().equalsIgnoreCase(code.trim()));
        log.debug("findByCode[0]: code = " + code + ", found = " + result.isPresent());
        return result;
    }
}