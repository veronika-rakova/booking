package ru.sfedu.booking.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.utils.CollectionUtils;
import ru.sfedu.booking.utils.EntityRules;
import ru.sfedu.booking.utils.MoneyUtils;

public class ReviewService {

    private static final Logger log = Logger.getLogger(ReviewService.class);

    private static final Comparator<Review> NEWEST_FIRST = Comparator.comparing(Review::getCreatedAt,
            Comparator.nullsLast(Comparator.reverseOrder()));

    public Optional<Review> leaveReview(Booking booking, int rating, String comment, LocalDateTime now) {
        log.debug("leaveReview[0]: start, bookingId = " + (booking == null ? null : booking.getId())
                + ", rating = " + rating + ", comment = " + comment + ", now = " + now);
        if (booking == null || now == null) {
            log.error("leaveReview[1]: booking or now is null");
            return Optional.empty();
        }
        if (!EntityRules.isValidRating(rating)) {
            log.error("leaveReview[2]: rating must be 1..5, got " + rating);
            return Optional.empty();
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            log.warn("leaveReview[3]: review is possible only for COMPLETED booking, current status = " + booking.getStatus());
            return Optional.empty();
        }
        if (booking.getReview() != null) {
            log.warn("leaveReview[4]: booking " + booking.getId() + " already has review");
            return Optional.empty();
        }
        Review review = new Review();
        review.setId(booking.getId());
        review.setRating(rating);
        review.setComment(comment == null ? "" : comment.trim());
        review.setCreatedAt(now);
        review.setBooking(booking);
        booking.setReview(review);
        log.info("leaveReview[5]: review added to booking " + booking.getId() + ", rating = " + rating);
        return Optional.of(review);
    }

    public List<Review> getRoomReviews(List<Booking> bookings, Long roomId) {
        log.debug("getRoomReviews[0]: start, roomId = " + roomId);
        if (roomId == null) {
            log.error("getRoomReviews[1]: roomId is null");
            return new ArrayList<>();
        }
        List<Booking> reviewed = CollectionUtils.filter(bookings, booking -> hasReviewOfRoom(booking, roomId));
        log.debug("getRoomReviews[2]: bookings with review = " + reviewed.size());
        List<Review> result = reviewed.stream()
                .map(Booking::getReview)
                .sorted(NEWEST_FIRST)
                .collect(Collectors.toList());
        log.info("getRoomReviews[3]: room " + roomId + " has " + result.size() + " reviews");
        return result;
    }

    public Optional<BigDecimal> getAverageRating(List<Booking> bookings, Long roomId) {
        log.debug("getAverageRating[0]: start, roomId = " + roomId);
        List<Review> reviews = getRoomReviews(bookings, roomId);
        if (reviews.isEmpty()) {
            log.warn("getAverageRating[1]: room " + roomId + " has no reviews, rating is unknown");
            return Optional.empty();
        }
        int sum = reviews.stream().mapToInt(Review::getRating).sum();
        log.debug("getAverageRating[2]: rating sum = " + sum + ", reviews count = " + reviews.size());
        BigDecimal result = BigDecimal.valueOf(sum)
                .divide(BigDecimal.valueOf(reviews.size()), MoneyUtils.SCALE, RoundingMode.HALF_UP);
        log.info("getAverageRating[3]: room " + roomId + " average rating = " + result);
        return Optional.of(result);
    }

    private boolean hasReviewOfRoom(Booking booking, Long roomId) {
        return booking.getReview() != null && booking.getRoom() != null && roomId.equals(booking.getRoom().getId());
    }
}