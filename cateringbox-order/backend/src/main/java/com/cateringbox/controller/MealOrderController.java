package com.cateringbox.controller;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.dto.DeliverOrderRequest;
import com.cateringbox.dto.IncreaseOrderRequest;
import com.cateringbox.dto.IncreaseOrderResponse;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.OrderModification;
import com.cateringbox.service.MealOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class MealOrderController {
  private final MealOrderService mealOrderService;

  public MealOrderController(MealOrderService mealOrderService) {
    this.mealOrderService = mealOrderService;
  }

  @GetMapping
  public Map<String, List<MealOrder>> listOrders(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String date) {
    return Map.of("orders", mealOrderService.listOrders(status, date));
  }

  @PostMapping
  public ResponseEntity<Map<String, MealOrder>> createOrder(@RequestBody CreateOrderRequest request) {
    MealOrder created = mealOrderService.createOrder(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("order", created));
  }

  @PostMapping("/{id}/confirm")
  public Map<String, MealOrder> confirmOrder(@PathVariable Long id) {
    MealOrder confirmed = mealOrderService.confirmOrder(id);
    return Map.of("order", confirmed);
  }

  @PostMapping("/{id}/increase")
  public IncreaseOrderResponse increaseOrder(
      @PathVariable Long id, @RequestBody(required = false) IncreaseOrderRequest request) {
    return mealOrderService.increaseOrderQuantity(id, request);
  }

  @GetMapping("/{id}/history")
  public Map<String, Object> getOrderHistory(@PathVariable Long id) {
    List<OrderModification> history = mealOrderService.getOrderHistory(id);
    return Map.of("orderId", id, "history", history);
  }

  @PostMapping("/{id}/deliver")
  public Map<String, MealOrder> deliverOrder(
      @PathVariable Long id, @RequestBody(required = false) DeliverOrderRequest request) {
    MealOrder delivered = mealOrderService.deliverOrder(id, request);
    return Map.of("order", delivered);
  }
}
