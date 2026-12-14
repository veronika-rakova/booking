package ru.sfedu.booking;

import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Client;

public class RegressionTest extends StorageTestBase {

    @Test
    public void testEmailIsUniqueIgnoringCase() {
        Client first = entities.savedClient();
        Client second = entities.newClient();
        second.setEmail(first.getEmail().toUpperCase());
        Assert.assertFalse(api.clients().create(second).isPresent());
        second.setEmail("other@example.com");
        Assert.assertTrue(api.clients().create(second).isPresent());
    }

    @Test
    public void testRoomNameAndPromoCodeAreUniqueIgnoringCase() {
        Room room = entities.savedRoom();
        Room sameName = entities.newRoom();
        sameName.setName(" " + room.getName().toLowerCase() + " ");
        Assert.assertFalse(api.rooms().create(sameName).isPresent());
        PromoCode promoCode = api.promoCodes().create(entities.newPromoCode()).orElseThrow();
        PromoCode sameCode = entities.newPromoCode();
        sameCode.setCode(promoCode.getCode().toLowerCase());
        Assert.assertFalse(api.promoCodes().create(sameCode).isPresent());
    }

    @Test
    public void testOwnValueIsNotDuplicate() {
        Client client = entities.savedClient();
        client.setEmail(client.getEmail().toUpperCase());
        Assert.assertTrue(api.clients().update(client).isPresent());
    }

    @Test
    public void testExportToDiskRoot() {
        Client client = entities.savedClient();
        String root = dataFolder.getRoot().toPath().toAbsolutePath().getRoot().toString();
        Assert.assertFalse(api.exportHistoryToFile(client.getId(), root));
    }
}