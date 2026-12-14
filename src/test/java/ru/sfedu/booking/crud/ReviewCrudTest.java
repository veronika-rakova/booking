package ru.sfedu.booking.crud;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.EntitySettings;
import ru.sfedu.booking.service.CrudService;

public class ReviewCrudTest extends CrudTestBase<Review, Long> {

    @Override
    protected CrudService<Review, Long> crud() {
        return api.reviews();
    }

    @Override
    protected EntitySettings<Review, Long> settings() {
        return EntityCatalog.REVIEW;
    }

    @Override
    protected Review newEntity() {
        return entities.newReview(entities.savedBooking());
    }

    @Override
    protected void change(Review entity) {
        entity.setComment("Хорошо");
    }

    @Override
    protected void spoil(Review entity) {
        entity.setRating(6);
    }

    @Test
    public void testSecondReviewOfBookingIsRefused() {
        Review review = saved();
        Assert.assertFalse(crud().create(entities.newReview(review.getBooking())).isPresent());
    }
}