package ru.sfedu.booking.model.users;

import java.util.ArrayList;
import java.util.List;

import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.common.PaymentMethod;

public class Client extends User {

    private int loyaltyPoints;
    private String companyName;
    private PaymentMethod preferredPaymentMethod;
    private List<Booking> bookings = new ArrayList<>();

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public void setLoyaltyPoints(int loyaltyPoints) {
        this.loyaltyPoints = loyaltyPoints;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public PaymentMethod getPreferredPaymentMethod() {
        return preferredPaymentMethod;
    }

    public void setPreferredPaymentMethod(PaymentMethod preferredPaymentMethod) {
        this.preferredPaymentMethod = preferredPaymentMethod;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings;
    }
}