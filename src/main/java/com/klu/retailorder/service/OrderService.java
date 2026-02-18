package com.klu.retailorder.service;

import com.klu.retailorder.model.*;
import com.klu.retailorder.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository,
                        CustomerRepository customerRepository,
                        ProductRepository productRepository) {

        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public Order createOrder(Order order) {

        // 1️⃣ Validate Customer
        Customer customer = customerRepository.findById(order.getCustomer().getId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        order.setCustomer(customer);

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 2️⃣ Process each Order Item
        for (OrderItem item : order.getOrderItems()) {

            Product product = productRepository.findById(item.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            // 3️⃣ Check stock
            if (product.getStockQuantity() < item.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for product: " + product.getName());
            }

            // 4️⃣ Set proper product reference
            item.setProduct(product);

            // 5️⃣ Set unit price from product
            item.setUnitPrice(product.getUnitPrice());

            // 6️⃣ Calculate line total
            BigDecimal lineTotal =
                    product.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));

            item.setLineTotal(lineTotal);

            // 7️⃣ Deduct stock
            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity());

            productRepository.save(product);

            // 8️⃣ Add to total amount
            totalAmount = totalAmount.add(lineTotal);

            // 9️⃣ Set back reference (IMPORTANT for JPA mapping)
            item.setOrder(order);
        }

        // 🔟 Set order total
        order.setTotalAmount(totalAmount);

        // Optional: set default status
        order.setStatus("PENDING");

        // 11️⃣ Save order
        return orderRepository.save(order);
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }
}