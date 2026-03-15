package com.shopsavvy.shopshavvy;

import com.shopsavvy.shopshavvy.model.order.CartId;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import com.shopsavvy.shopshavvy.model.user.Customer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CartIdEqualsTest {

    @Test
    void cartId_equalityBasedOnFieldValues() {
        Customer c = new Customer();
        c.setId("customer-1");

        ProductVariation pv = new ProductVariation();
        pv.setId("variation-1");

        CartId id1 = new CartId();
        id1.setCustomer(c);
        id1.setProductVariation(pv);

        CartId id2 = new CartId();
        id2.setCustomer(c);
        id2.setProductVariation(pv);

        assertEquals(id1, id2,
                "Two CartIds with same fields must be equal");
        assertEquals(id1.hashCode(), id2.hashCode(),
                "Equal objects must have equal hashCodes");
    }

    @Test
    void cartId_differentCustomer_notEqual() {
        Customer c1 = new Customer(); c1.setId("c1");
        Customer c2 = new Customer(); c2.setId("c2");
        ProductVariation pv = new ProductVariation(); pv.setId("v1");

        CartId id1 = new CartId(); id1.setCustomer(c1); id1.setProductVariation(pv);
        CartId id2 = new CartId(); id2.setCustomer(c2); id2.setProductVariation(pv);

        assertNotEquals(id1, id2);
    }
}