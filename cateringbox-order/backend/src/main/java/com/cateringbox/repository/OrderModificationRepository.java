package com.cateringbox.repository;

import com.cateringbox.model.OrderModification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderModificationRepository extends JpaRepository<OrderModification, Long> {
  List<OrderModification> findByOrderIdOrderByIdAsc(Long orderId);
}
