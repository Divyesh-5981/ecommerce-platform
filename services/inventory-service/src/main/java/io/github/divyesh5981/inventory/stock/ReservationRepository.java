package io.github.divyesh5981.inventory.stock;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReservationRepository extends JpaRepository<Reservation, UUID> {

  List<Reservation> findByOrderId(UUID orderId);
}
