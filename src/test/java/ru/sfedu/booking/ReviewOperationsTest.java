package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;

public class ReviewOperationsTest extends ClientFixture {

    @Test
    public void testLeaveReviewSuccess() {
        Optional<Review> result = api.leaveReview(completedBooking, 5, "  Great room  ", now);
        System.out.println("Review: rating = " + result.map(Review::getRating).orElse(null)
                + ", comment = '" + result.map(Review::getComment).orElse(null) + "'");
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(5, result.get().getRating());
        Assert.assertEquals("Great room", result.get().getComment());
        Assert.assertSame(result.get(), completedBooking.getReview());
        Assert.assertSame(completedBooking, result.get().getBooking());
    }

    @Test
    public void testLeaveReviewForNotCompletedBooking() {
        Optional<Review> confirmed = api.leaveReview(confirmedBooking, 4, "Not yet", now);
        Optional<Review> cancelled = api.leaveReview(cancelledBooking, 4, "Cancelled", now);
        System.out.println("Review for confirmed: " + confirmed.isPresent() + ", for cancelled: " + cancelled.isPresent());
        Assert.assertFalse(confirmed.isPresent());
        Assert.assertFalse(cancelled.isPresent());
        Assert.assertNull(confirmedBooking.getReview());
    }

    @Test
    public void testLeaveReviewTwice() {
        Optional<Review> first = api.leaveReview(completedBooking, 5, "First", now);
        Optional<Review> second = api.leaveReview(completedBooking, 1, "Second", now);
        System.out.println("First review: " + first.isPresent() + ", second review: " + second.isPresent());
        Assert.assertTrue(first.isPresent());
        Assert.assertFalse(second.isPresent());
        Assert.assertEquals(5, completedBooking.getReview().getRating());
    }

    @Test
    public void testLeaveReviewInvalidRating() {
        Optional<Review> zero = api.leaveReview(completedBooking, 0, "Zero", now);
        Optional<Review> six = api.leaveReview(completedBooking, 6, "Six", now);
        System.out.println("Rating 0: " + zero.isPresent() + ", rating 6: " + six.isPresent());
        Assert.assertFalse(zero.isPresent());
        Assert.assertFalse(six.isPresent());
        Assert.assertNull(completedBooking.getReview());
    }

    @Test
    public void testGetRoomReviewsNewestFirst() {
        Booking second = new Booking();
        second.setId(10L);
        second.setRoom(blueRoom);
        second.setClient(bob);
        second.setStatus(BookingStatus.COMPLETED);
        bookings.add(second);
        api.leaveReview(completedBooking, 4, "Good", LocalDateTime.of(2026, 11, 21, 9, 0));
        api.leaveReview(second, 2, "Noisy", LocalDateTime.of(2026, 11, 28, 9, 0));
        List<Review> reviews = api.getRoomReviews(bookings, blueRoom.getId());
        System.out.println("Blue room reviews count: " + reviews.size() + ", first comment: " + reviews.get(0).getComment());
        Assert.assertEquals(2, reviews.size());
        Assert.assertEquals("Noisy", reviews.get(0).getComment());
        Assert.assertEquals("Good", reviews.get(1).getComment());
    }

    @Test
    public void testGetRoomReviewsNoReviews() {
        List<Review> reviews = api.getRoomReviews(bookings, greenRoom.getId());
        List<Review> nullRoom = api.getRoomReviews(bookings, null);
        System.out.println("Green room reviews: " + reviews.size() + ", null room reviews: " + nullRoom.size());
        Assert.assertTrue(reviews.isEmpty());
        Assert.assertTrue(nullRoom.isEmpty());
    }

    @Test
    public void testGetAverageRating() {
        Booking second = new Booking();
        second.setId(10L);
        second.setRoom(blueRoom);
        second.setStatus(BookingStatus.COMPLETED);
        bookings.add(second);
        Booking third = new Booking();
        third.setId(11L);
        third.setRoom(blueRoom);
        third.setStatus(BookingStatus.COMPLETED);
        bookings.add(third);
        api.leaveReview(completedBooking, 5, "", now);
        api.leaveReview(second, 4, "", now);
        api.leaveReview(third, 4, "", now);
        Optional<BigDecimal> average = api.getAverageRating(bookings, blueRoom.getId());
        System.out.println("Blue room average rating: " + average.orElse(null));
        Assert.assertEquals(new BigDecimal("4.33"), average.get());
    }

    @Test
    public void testGetAverageRatingWithoutReviews() {
        Optional<BigDecimal> average = api.getAverageRating(bookings, greenRoom.getId());
        System.out.println("Green room average rating present: " + average.isPresent());
        Assert.assertFalse(average.isPresent());
    }
}