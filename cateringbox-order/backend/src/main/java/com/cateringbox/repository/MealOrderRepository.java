package com.cateringbox.repository;

import com.cateringbox.model.MealOrder;
import com.cateringbox.model.OrderStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long> {
  List<MealOrder> findAllByOrderByIdAsc();

  @Query(
      "SELECT COALESCE(SUM(o.quantity), 0) FROM MealOrder o "
          + "WHERE o.menuItem.id = :menuItemId "
          + "AND o.deliveryDate = :deliveryDate "
          + "AND o.status <> :excludedStatus")
  int sumReservedQuantity(
      @Param("menuItemId") Long menuItemId,
      @Param("deliveryDate") LocalDate deliveryDate,
      @Param("excludedStatus") OrderStatus excludedStatus);
}
