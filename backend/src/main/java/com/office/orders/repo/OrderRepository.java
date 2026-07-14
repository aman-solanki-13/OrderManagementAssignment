package com.office.orders.repo;

import com.office.orders.entity.OrderStatus;
import com.office.orders.entity.SupplyOrder;
import com.office.orders.entity.User;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<SupplyOrder, Long> {

    List<SupplyOrder> findByCreatedByOrderByUpdatedAtDesc(User createdBy);

    List<SupplyOrder> findByStatusInOrderByUpdatedAtDesc(Collection<OrderStatus> statuses);

    @Query("""
        select distinct o from SupplyOrder o
        join o.items oi
        where o.status in :statuses
          and oi.item.id in :itemIds
          and (:excludeOrderId is null or o.id <> :excludeOrderId)
        """)
    List<SupplyOrder> findConflictingOrders(
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("itemIds") Collection<Long> itemIds,
            @Param("excludeOrderId") Long excludeOrderId);
}
