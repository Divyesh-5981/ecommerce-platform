package io.github.divyesh5981.order.order;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {

  Optional<CustomerOrder> findByCustomerIdAndIdempotencyKey(String customerId, String key);

  Optional<CustomerOrder> findByIdAndCustomerId(UUID id, String customerId);

  Page<CustomerOrder> findByCustomerId(String customerId, Pageable pageable);
}
