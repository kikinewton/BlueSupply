package com.logistics.supply.repository;

import com.logistics.supply.common.annotations.IntegrationTest;
import com.logistics.supply.model.RequestItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
class RequestItemRepositoryTest {

    @Autowired
    RequestItemRepository requestItemRepository;

    /**
     * Seed data (init_script.sql):
     *   request_item_quotations: (100→100), (103→101), (103→111)
     * Querying quotation IDs [100, 101] should return request items 100 and 103.
     */
    @Test
    void findRequestItemsUnderQuotations_returnsCorrectItems() {
        List<Integer> quotationIds = List.of(100, 101);

        List<RequestItem> result = requestItemRepository.findRequestItemsUnderQuotations(quotationIds);

        assertEquals(2, result.size());
        List<Integer> ids = result.stream().map(RequestItem::getId).toList();
        assertTrue(ids.contains(100));
        assertTrue(ids.contains(103));
    }
}
