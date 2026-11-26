package cl.duoc.mspedidos.event;

import java.math.BigDecimal;

public record PedidoCreadoEvent(
        String eventId,
        String tipo,
        Long pedidoId,
        BigDecimal total,
        String estado,
        String origen,
        String fecha
) {
}