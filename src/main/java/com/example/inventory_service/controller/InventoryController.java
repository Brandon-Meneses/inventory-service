package com.example.inventory_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/inventory")
public class InventoryController {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InventoryController.class);


    // Stock en memoria (puedes cambiarlo luego por DB)
    private final Map<String, Integer> stock = new ConcurrentHashMap<>(Map.of(
            "BOOK-1", 10,
            "BOOK-2", 5,
            "BOOK-3", 2
    ));

    // Consultar stock (útil para pruebas)
    @GetMapping("/stock")
    public Map<String, Integer> stock() { return stock; }

    // Reservar: order-service envía { "BOOK-1": 1, "BOOK-2": 2 }
    @PostMapping("/reserve")
    public ResponseEntity<?> reserve(@RequestBody Map<String,Integer> items){
        log.info("Reserva solicitada: {}", items);

        // 1) Validar disponibilidad primero (sin mutar)
        for (var e: items.entrySet()) {
            int available = stock.getOrDefault(e.getKey(), 0);
            if (available < e.getValue()) {
                log.warn("Sin stock para {} (disp={}, req={})", e.getKey(), available, e.getValue());
                return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT)
                        .body(Map.of("error","Sin stock para "+e.getKey()));
            }
        }
        // 2) Descontar
        items.forEach((sku, qty) -> stock.put(sku, stock.getOrDefault(sku, 0) - qty));

        log.info("Reserva OK. Stock actualizado: {}", stock);
        return ResponseEntity.ok(Map.of("reserved", items, "stock", stock));
    }

    // (Opcional) liberar/cancelar reserva
    @PostMapping("/cancel/{orderId}")
    public ResponseEntity<?> cancel(@PathVariable String orderId, @RequestBody Map<String, Integer> items) {
        items.forEach((sku, qty) -> stock.put(sku, stock.getOrDefault(sku, 0) + qty));
        return ResponseEntity.ok(Map.of("cancelledForOrder", orderId, "returned", items));
    }
}
