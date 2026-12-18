package com.cateringbox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.cateringbox.dto.DeliverOrderRequest;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.MenuItem;
import com.cateringbox.model.OrderStatus;
import com.cateringbox.repository.MealOrderRepository;
import com.cateringbox.repository.MenuItemRepository;
import com.cateringbox.repository.OrderModificationRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MealOrderBillingTest {

  @Test
  void deliverOrderCapsServiceFeeAt150000AndRoundsUpThousands() {
    MealOrderRepository orderRepo = mock(MealOrderRepository.class);
    MenuItemRepository menuRepo = mock(MenuItemRepository.class);
    OrderModificationRepository modRepo = mock(OrderModificationRepository.class);

    MealOrderService service =
        new MealOrderService(orderRepo, menuRepo, modRepo, "2026-12-16");

    // Case A: subtotal = 3,200,000 -> 5% = 160,000 -> capped at 150,000; VAT = 8% of 3,350,000 = 268,000; total = 3,618,000
    MenuItem item = new MenuItem();
    item.setId(1L);
    item.setName("Set tiec cao cap");
    item.setUnitPrice(80_000);
    item.setDailyLimit(100);

    MealOrder highValueOrder = new MealOrder();
    highValueOrder.setId(100L);
    highValueOrder.setMenuItem(item);
    highValueOrder.setCompanyName("Cong ty Dai Phat");
    highValueOrder.setDeliveryDate(LocalDate.parse("2026-12-16"));
    highValueOrder.setQuantity(40);
    highValueOrder.setUnitPrice(80_000);
    highValueOrder.setBaseAmount(3_200_000);
    highValueOrder.setStatus(OrderStatus.CONFIRMED);

    when(orderRepo.findById(100L)).thenReturn(Optional.of(highValueOrder));
    when(orderRepo.save(any(MealOrder.class))).thenAnswer(inv -> inv.getArgument(0));

    MealOrder delivered = service.deliverOrder(100L, new DeliverOrderRequest());
    assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
    assertEquals(150_000, delivered.getServiceFee());
    assertEquals(268_000, delivered.getVatAmount());
    assertEquals(3_618_000, delivered.getTotalAmount());

    // Case B: subtotal = 1,224,000 -> 5% = 61,200 -> rounded UP to 62,000 (not 61,000)
    assertEquals(62_000, service.calculateServiceFee(1_224_000L, 0));
  }
}
