package com.cateringbox.service;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.dto.IncreaseOrderRequest;
import com.cateringbox.dto.IncreaseOrderResponse;
import com.cateringbox.exception.ApiException;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.MenuItem;
import com.cateringbox.model.OrderModification;
import com.cateringbox.model.OrderStatus;
import com.cateringbox.repository.MealOrderRepository;
import com.cateringbox.repository.MenuItemRepository;
import com.cateringbox.repository.OrderModificationRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MealOrderService {
  public static final int MIN_ORDER_QUANTITY = 5;
  public static final int MAX_ADDED_QUANTITY_PER_INCREASE = 30;
  public static final int MAX_MODIFY_COUNT = 2;

  private final MealOrderRepository mealOrderRepository;
  private final MenuItemRepository menuItemRepository;
  private final OrderModificationRepository orderModificationRepository;
  private final String configuredToday;

  public MealOrderService(
      MealOrderRepository mealOrderRepository,
      MenuItemRepository menuItemRepository,
      OrderModificationRepository orderModificationRepository,
      @Value("${cateringbox.today:2026-12-16}") String configuredToday) {
    this.mealOrderRepository = mealOrderRepository;
    this.menuItemRepository = menuItemRepository;
    this.orderModificationRepository = orderModificationRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<MenuItem> listMenuItems() {
    return menuItemRepository.findAllByOrderByIdAsc();
  }

  public int getRemainingServings(MenuItem menuItem, LocalDate deliveryDate) {
    int reserved =
        mealOrderRepository.sumReservedQuantity(
            menuItem.getId(), deliveryDate, OrderStatus.CANCELLED);
    return Math.max(0, menuItem.getDailyLimit() - reserved);
  }

  public List<MealOrder> listOrders(String statusFilter) {
    return listOrders(statusFilter, null);
  }

  public List<MealOrder> listOrders(String statusFilter, String dateFilter) {
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    LocalDate deliveryDate = null;
    if (dateFilter != null && !dateFilter.isEmpty()) {
      deliveryDate = parseStrictDate(dateFilter, "date");
    }

    List<MealOrder> orders = mealOrderRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }
    if (deliveryDate != null) {
      final LocalDate targetDate = deliveryDate;
      orders = orders.stream().filter(o -> targetDate.equals(o.getDeliveryDate())).toList();
    }
    return orders;
  }

  @Transactional
  public MealOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCompanyName() == null || request.getCompanyName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "companyName is required");
    }
    if (request.getMenuItemId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "menuItemId is required");
    }
    MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
    LocalDate deliveryDate = parseStrictDate(request.getDeliveryDate(), "deliveryDate");
    if (!deliveryDate.isAfter(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "deliveryDate must be after today");
    }
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < MIN_ORDER_QUANTITY) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 5");
    }

    int remaining = getRemainingServings(menuItem, deliveryDate);
    if (quantity > remaining) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Requested quantity exceeds remaining servings (" + remaining + " left)");
    }

    MealOrder order = new MealOrder();
    order.setMenuItem(menuItem);
    order.setCompanyName(request.getCompanyName().trim());
    order.setDeliveryDate(deliveryDate);
    order.setQuantity(quantity);
    order.setUnitPrice(menuItem.getUnitPrice());
    order.setBaseAmount(quantity * menuItem.getUnitPrice());
    order.setStatus(OrderStatus.PENDING);
    return mealOrderRepository.save(order);
  }

  @Transactional
  public MealOrder confirmOrder(Long id) {
    MealOrder order =
        mealOrderRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING orders can be confirmed");
    }
    if (order.getDeliveryDate().isBefore(getToday())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Cannot confirm order with past deliveryDate");
    }

    order.setStatus(OrderStatus.CONFIRMED);
    return mealOrderRepository.save(order);
  }

  public int calculateIncreaseFee(int addedQuantity, int unitPrice) {
    int firstTier = Math.min(addedQuantity, 10);
    int secondTier = Math.max(0, addedQuantity - 10);
    long firstTierFee = (long) firstTier * unitPrice;
    long secondTierFee = ((long) secondTier * unitPrice * 90L + 50L) / 100L;
    return Math.toIntExact(firstTierFee + secondTierFee);
  }

  @Transactional
  public IncreaseOrderResponse increaseOrderQuantity(Long id, IncreaseOrderRequest request) {
    MealOrder order =
        mealOrderRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

    if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Only PENDING or CONFIRMED orders can increase quantity");
    }

    if (request == null || request.getNewQuantity() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity is required");
    }

    int newQuantity = request.getNewQuantity();
    int oldQuantity = order.getQuantity();
    if (newQuantity <= oldQuantity) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "newQuantity must be greater than current quantity");
    }

    int addedQuantity = newQuantity - oldQuantity;
    if (addedQuantity > MAX_ADDED_QUANTITY_PER_INCREASE) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Cannot add more than 30 servings in a single modification");
    }

    LocalDate today = getToday();
    if (!order.getDeliveryDate().isAfter(today)) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Cannot increase quantity on or after deliveryDate");
    }

    // Self-decided rule (SPEC.md Section 3): orders for tomorrow (TODAY + 1) have passed 15:00 cutoff
    if (!order.getDeliveryDate().isAfter(today.plusDays(1))) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Cannot increase quantity after kitchen cutoff time (deliveryDate must be at least 2 days after today)");
    }

    if (order.getModifyCount() >= MAX_MODIFY_COUNT) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Order has already been increased the maximum of 2 times");
    }

    int remaining = getRemainingServings(order.getMenuItem(), order.getDeliveryDate());
    if (addedQuantity > remaining) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Added quantity exceeds remaining servings (" + remaining + " left)");
    }

    int fee = calculateIncreaseFee(addedQuantity, order.getUnitPrice());
    order.setQuantity(newQuantity);
    order.setModifyCount(order.getModifyCount() + 1);
    order.setAddedAmount(order.getAddedAmount() + fee);
    MealOrder updatedOrder = mealOrderRepository.save(order);

    OrderModification modification =
        new OrderModification(id, oldQuantity, newQuantity, addedQuantity, fee, today);
    orderModificationRepository.save(modification);

    List<OrderModification> history = orderModificationRepository.findByOrderIdOrderByIdAsc(id);
    return new IncreaseOrderResponse(updatedOrder, fee, history);
  }

  public List<OrderModification> getOrderHistory(Long id) {
    if (!mealOrderRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Order not found");
    }
    return orderModificationRepository.findByOrderIdOrderByIdAsc(id);
  }
}
