package com.epam.erms;

import com.epam.erms.domain.*;
import com.epam.erms.security.CurrentUser;
import java.math.BigDecimal;
import java.util.Set;

public final class TestData {
    private TestData() {
    }

    public static CurrentUser caller(long id, Role... roles) {
        return new CurrentUser(id, "user" + id, Set.of(roles));
    }

    public static Claim claim(long id, long ownerId, ClaimStatus status) {
        Claim c = new Claim();
        c.id = id;
        c.ownerId = ownerId;
        c.status = status;
        c.reference = "EXP-" + id;
        return c;
    }

    public static LineItem item(long id, long claimId, String amount, String merchant) {
        LineItem i = new LineItem();
        i.id = id;
        i.claimId = claimId;
        i.categoryId = 1L;
        i.amount = new BigDecimal(amount);
        i.merchant = merchant;
        return i;
    }

    public static User user(long id, String username, Long managerId, Role... roles) {
        User u = new User();
        u.id = id;
        u.username = username;
        u.managerId = managerId;
        u.roles.addAll(Set.of(roles));
        return u;
    }
}
