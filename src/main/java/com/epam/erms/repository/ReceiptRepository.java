package com.epam.erms.repository;

import com.epam.erms.domain.Receipt;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    boolean existsByLineItemId(Long lineItemId);

    void deleteByLineItemId(Long lineItemId);

    @Query("select new com.epam.erms.repository.ReceiptInfo(r.id, r.lineItemId, r.fileName, r.contentType, r.fileSize) "
            + "from Receipt r where r.lineItemId in :ids")
    List<ReceiptInfo> findInfoByLineItemIds(@Param("ids") Collection<Long> ids);
}
