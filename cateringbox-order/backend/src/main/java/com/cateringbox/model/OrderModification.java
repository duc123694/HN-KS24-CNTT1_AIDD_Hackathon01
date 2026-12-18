package com.cateringbox.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "meal_order_modifications")
public class OrderModification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_id", nullable = false)
  private Long orderId;

  @Column(name = "old_quantity", nullable = false)
  private int oldQuantity;

  @Column(name = "new_quantity", nullable = false)
  private int newQuantity;

  @Column(name = "added_quantity", nullable = false)
  private int addedQuantity;

  @Column(name = "fee", nullable = false)
  private int fee;

  @Column(name = "modified_date", nullable = false)
  private LocalDate modifiedDate;

  public OrderModification() {}

  public OrderModification(
      Long orderId,
      int oldQuantity,
      int newQuantity,
      int addedQuantity,
      int fee,
      LocalDate modifiedDate) {
    this.orderId = orderId;
    this.oldQuantity = oldQuantity;
    this.newQuantity = newQuantity;
    this.addedQuantity = addedQuantity;
    this.fee = fee;
    this.modifiedDate = modifiedDate;
  }

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Long getOrderId() { return orderId; }
  public void setOrderId(Long orderId) { this.orderId = orderId; }

  public int getOldQuantity() { return oldQuantity; }
  public void setOldQuantity(int oldQuantity) { this.oldQuantity = oldQuantity; }

  public int getNewQuantity() { return newQuantity; }
  public void setNewQuantity(int newQuantity) { this.newQuantity = newQuantity; }

  public int getAddedQuantity() { return addedQuantity; }
  public void setAddedQuantity(int addedQuantity) { this.addedQuantity = addedQuantity; }

  public int getFee() { return fee; }
  public void setFee(int fee) { this.fee = fee; }

  public LocalDate getModifiedDate() { return modifiedDate; }
  public void setModifiedDate(LocalDate modifiedDate) { this.modifiedDate = modifiedDate; }
}
